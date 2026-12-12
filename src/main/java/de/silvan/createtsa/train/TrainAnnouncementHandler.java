package de.silvan.createtsa.train;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.signal.SignalBlock.SignalType;
import com.simibubi.create.content.trains.signal.SignalEdgeGroup;
import net.createmod.catnip.data.Pair;
import java.lang.reflect.Field;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.signal.SignalBoundary;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.schedule.ScheduleRuntime;
import de.silvan.createtsa.config.TSAConfig;
import de.silvan.createtsa.network.TrainAnnouncementPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import java.text.Normalizer;

public final class TrainAnnouncementHandler {
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();
    private static final class Trip {
        Object instruction, destination;
        int moving;
        boolean next, arrival;
        Object delaySignal;
        int delayTicks, movingSinceDelay, delayGapTicks;
        boolean delayChain;
        Object delaySide;
        boolean delayAnnounced;
        Trip(Object i, Object d) { instruction = i; destination = d; }
    }
    public static void tick(ServerTickEvent.Post event) {
        if (!TSAConfig.ANNOUNCEMENTS.get()) { TRIPS.clear(); return; }
        TRIPS.keySet().retainAll(Create.RAILWAYS.trains.keySet());
        for (Train train : Create.RAILWAYS.trains.values()) {
            var r = train.runtime;
            var destination = train.navigation.destination;
            if (r.schedule == null || r.state != ScheduleRuntime.State.IN_TRANSIT || destination == null ||
                    train.invalid || train.derailed || r.currentEntry < 0 || r.currentEntry >= r.schedule.entries.size() ||
                    !(r.schedule.entries.get(r.currentEntry).instruction instanceof AnnouncementDestination instruction)) {
                TRIPS.remove(train.id); continue;
            }
            if (r.paused) { TRIPS.remove(train.id); continue; }
            Trip trip = TRIPS.get(train.id);
            if (trip == null || trip.instruction != instruction || trip.destination != destination) {
                trip = new Trip(instruction, destination); TRIPS.put(train.id, trip);
                // Do not replay announcements for a trip already underway when loading a world.
                if (r.ticksInTransit > 20) trip.next = true;
            }
            if (Math.abs(train.speed) > 0.001 && train.getCurrentStation() == null) trip.moving++;
            if (checkDelay(train, trip)) {
                sendClip(train, destination.name, false, false, "delay");
            }
            if (trip.moving == 0 && !trip.next) continue;
            boolean near = train.navigation.distanceToDestination <= TSAConfig.ARRIVAL_DISTANCE.get();
            if (!trip.next && trip.moving >= TSAConfig.AFTER_DEPARTURE.get() * 20) {
                trip.next = true;
                if (TSAConfig.NEXT_STOP.get() && (!near || !TSAConfig.ARRIVAL.get())) send(train, instruction, destination.name, false);
            }
            if (!trip.arrival && near && TSAConfig.ARRIVAL.get()) {
                trip.arrival = true; trip.next = true;
                send(train, instruction, destination.name, true);
            }
        }
    }
    // Normal signals retain the original behavior. Chain signals use the
    // exact route-specific groups collected by Create's navigation scout.
    private static final Field CHAIN_GROUPS = findChainGroups();
    private static boolean chainAccessWarning;

    private static Field findChainGroups() {
        try {
            Field field = Navigation.class.getDeclaredField("waitingForChainedGroups");
            if (field.trySetAccessible()) return field;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fail closed on incompatible Create versions.
        }
        return null;
    }

    private static boolean hasOtherTrain(SignalEdgeGroup group, Train train) {
        return group != null && group.trains.stream()
                .anyMatch(other -> other != train && !other.invalid);
    }

    private static boolean chainBlockedByTrain(Train train, SignalBoundary signal, boolean side) {
        // Read only: do not modify Create's routing or signal reservations.
        if (CHAIN_GROUPS == null) {
            warnChainAccess();
            return false;
        }
        try {
            Object value = CHAIN_GROUPS.get(train.navigation);
            if (!(value instanceof Map<?, ?> groups) || groups.isEmpty()) return false;
            UUID firstGroup = signal.groups.get(side);
            if (firstGroup == null || !groups.containsKey(firstGroup)) return false;
            boolean occupied = false;
            for (var entry : groups.entrySet()) {
                if (!(entry.getKey() instanceof UUID id)
                        || !(entry.getValue() instanceof Pair<?, ?> boundary)
                        || !(boundary.getFirst() instanceof SignalBoundary point)
                        || !(boundary.getSecond() instanceof Boolean direction)) return false;
                if (point.isForcedRed(direction)) return false;
                SignalEdgeGroup group = Create.RAILWAYS.signalEdgeGroups.get(id);
                if (group == null) return false;
                if (hasOtherTrain(group, train)) occupied = true;
            }
            return occupied;
        } catch (IllegalAccessException | RuntimeException ex) {
            warnChainAccess();
            return false;
        }
    }

    private static void warnChainAccess() {
        if (!chainAccessWarning) {
            chainAccessWarning = true;
            org.slf4j.LoggerFactory.getLogger(TrainAnnouncementHandler.class)
                    .warn("TSA: Cannot read Create chain signal groups; chain delay announcements disabled for this check.");
        }
    }

    // Create periodically replans at chain signals. Preserve confirmed waiting
    // time across short gaps, but never announce without fresh occupancy evidence.
    private static final int CHAIN_GRACE_TICKS = 10;

    private static void resetDelayWait(Trip trip) {
        trip.delayTicks = 0;
        trip.delayGapTicks = 0;
        trip.delayChain = false;
    }

    private static boolean tolerateChainGap(Trip trip) {
        if (trip.delayChain && ++trip.delayGapTicks <= CHAIN_GRACE_TICKS) {
            return false;
        }
        resetDelayWait(trip);
        return false;
    }

    private static boolean checkDelay(Train train, Trip trip) {
        var nav = train.navigation;
        var waiting = nav.waitingForSignal;
        if (!TSAConfig.SIGNAL_DELAY.get() || train.graph == null) {
            resetDelayWait(trip);
            return false;
        }
        if (Math.abs(train.speed) > 0.001) {
            resetDelayWait(trip);
            if (++trip.movingSinceDelay >= 40) {
                trip.delayAnnounced = false;
                trip.delaySignal = null;
                trip.delaySide = null;
            }
            return false;
        }
        trip.movingSinceDelay = 0;
        if (waiting == null) return tolerateChainGap(trip);
        if (!Objects.equals(trip.delaySignal, waiting.getFirst())
                || !Objects.equals(trip.delaySide, waiting.getSecond())) {
            resetDelayWait(trip);
            trip.delaySignal = waiting.getFirst();
            trip.delaySide = waiting.getSecond();
            trip.delayAnnounced = false;
        }
        boolean side = waiting.getSecond();
        SignalBoundary signal = train.graph.getPoint(EdgePointType.SIGNAL, waiting.getFirst());
        if (signal == null || signal.isForcedRed(side)) {
            resetDelayWait(trip);
            return false;
        }
        boolean chain = signal.types.get(side) == SignalType.CROSS_SIGNAL;
        var group = Create.RAILWAYS.signalEdgeGroups.get(signal.groups.get(side));
        boolean occupied = chain ? chainBlockedByTrain(train, signal, side)
                : hasOtherTrain(group, train);
        if (!occupied) {
            if (chain) return tolerateChainGap(trip);
            resetDelayWait(trip);
            return false;
        }
        trip.delayChain = chain;
        trip.delayGapTicks = 0;
        if (trip.delayAnnounced) return false;
        trip.delayTicks++;

        if (trip.delayTicks < TSAConfig.SIGNAL_DELAY_SECONDS.get() * 20) return false;
        trip.delayAnnounced = true;
        return true;
    }
    public static String stationKey(String name) {
        return Normalizer.normalize(name.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss"), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }
    private static void send(Train train, AnnouncementDestination instruction, String station, boolean arrival) {
        sendClip(train, station, instruction.complete(), arrival, instruction.side());
    }
    private static void sendClip(Train train, String station, boolean complete, boolean arrival, String side) {
        String key = side.equals("delay") ? "signal_delay" : stationKey(station);
        if (key.isEmpty() || key.length() > 200) return;
        Map<ServerLevel, List<CarriageContraptionEntity>> byLevel = new HashMap<>();
        for (var carriage : train.carriages) carriage.forEachPresentEntity(entity -> {
            if (entity.isAlive() && entity.level() instanceof ServerLevel level)
                byLevel.computeIfAbsent(level, l -> new ArrayList<>()).add(entity);
        });
        int range = TSAConfig.INTERIOR_RANGE.get();
        for (var entry : byLevel.entrySet()) {
            for (ServerPlayer player : entry.getKey().players()) {
                var pos = player.position();
                int[] ids = entry.getValue().stream().filter(e -> e.getBoundingBox().inflate(range + 8).contains(pos))
                    .limit(128).mapToInt(e -> e.getId()).toArray();
                if (ids.length == 0) continue;
                PacketDistributor.sendToPlayer(player, new TrainAnnouncementPacket(train.id, ids, key,
                    complete, arrival, side, TSAConfig.GONG.get(), range, TSAConfig.INTERIOR_VOLUME.get().floatValue()));
            }
        }
    }
    public static void stop(ServerStoppedEvent event) { TRIPS.clear(); }
}
