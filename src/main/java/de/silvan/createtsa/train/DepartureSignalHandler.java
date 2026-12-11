package de.silvan.createtsa.train;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.schedule.ScheduleRuntime;
import com.simibubi.create.content.trains.station.GlobalStation;
import de.silvan.createtsa.CreateTSA;
import de.silvan.createtsa.config.TSAConfig;
import de.silvan.createtsa.network.DepartureAudioPacket;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DepartureSignalHandler {
    // Each new wait condition gets a new NBT context in Create.
    private static final Map<UUID, CompoundTag> WARNED = new HashMap<>();

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!TSAConfig.ENABLED.get()) return;
        WARNED.keySet().retainAll(Create.RAILWAYS.trains.keySet());
        for (Train train : Create.RAILWAYS.trains.values()) {
            ScheduleRuntime runtime = train.runtime;
            if (runtime.state != ScheduleRuntime.State.POST_TRANSIT || runtime.schedule == null) {
                WARNED.remove(train.id);
                continue;
            }
            if (runtime.paused || train.invalid || train.derailed || train.navigation.destination != null) continue;
            GlobalStation station = train.getCurrentStation();
            if (station == null || Math.abs(train.speed) > 0.001) continue;
            int index = runtime.currentEntry;
            var schedule = runtime.schedule;
            if (index < 0 || index >= schedule.entries.size()) continue;
            // No departure after the final stop of a non-cyclic schedule.
            if (!schedule.cyclic && index == schedule.entries.size() - 1) continue;
            var entry = schedule.entries.get(index);
            if (entry.conditions.size() != 1 || entry.conditions.get(0).size() != 1) continue;
            if (!(entry.conditions.get(0).get(0) instanceof SignalDelayCondition delay)) continue;
            if (runtime.conditionContext.isEmpty() || runtime.conditionProgress.isEmpty()
                    || runtime.conditionProgress.get(0) != 0) continue;
            CompoundTag context = runtime.conditionContext.get(0);
            if (WARNED.get(train.id) == context) continue;
            int remaining = delay.totalWaitTicks() - context.getInt("Time");
            int warning = TSAConfig.WARNING_SECONDS.get() * 20;
            // Short stops are intentionally skipped rather than giving a late warning.
            if (remaining != warning) continue;
            if (station.getBlockEntityDimension() == null || station.getBlockEntityPos() == null) continue;
            ServerLevel level = event.getServer().getLevel(station.getBlockEntityDimension());
            if (level == null || !level.isLoaded(station.getBlockEntityPos())) continue;
            Vec3 pos = Vec3.atCenterOf(station.getBlockEntityPos());
            int range = TSAConfig.MAX_RANGE.get();
            int full = Math.min(TSAConfig.FULL_VOLUME_RANGE.get(), range - 1);
            var packet = new DepartureAudioPacket(pos.x, pos.y, pos.z,
                    TSAConfig.VOLUME.get().floatValue(), range, full,
                    TSAConfig.ATTENUATION_EXPONENT.get());
            // Include nearby players who may enter the audible radius during playback.
            double deliveryRange = range + 32.0;
            for (var player : level.players()) {
                if (player.distanceToSqr(pos) <= deliveryRange * deliveryRange)
                    PacketDistributor.sendToPlayer(player, packet);
            }
            WARNED.put(train.id, context);
            CreateTSA.LOGGER.info("Departure warning: {} at {}", train.name.getString(), station.name);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        WARNED.clear();
    }
    private DepartureSignalHandler() {}
}
