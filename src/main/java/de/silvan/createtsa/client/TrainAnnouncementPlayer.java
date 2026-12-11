package de.silvan.createtsa.client;

import de.silvan.createtsa.CreateTSA;
import de.silvan.createtsa.network.TrainAnnouncementPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import java.util.*;

public final class TrainAnnouncementPlayer {
    private static final Map<UUID, ArrayDeque<Sequence>> QUEUES = new HashMap<>();
    private static boolean registered;
    private static final String BASE = "announcements/";
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("create_tsa", BASE + path); }
    static boolean exists(String path) {
        var mc = Minecraft.getInstance();
        return mc.getSoundManager().getSoundEvent(id(path)) != null && mc.getResourceManager().getResource(
            ResourceLocation.fromNamespaceAndPath("create_tsa", "sounds/" + BASE + path + ".ogg")).isPresent();
    }
    public static void accept(TrainAnnouncementPacket p) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !p.station().matches("[a-z0-9_]+")) return;
        if (!registered) { NeoForge.EVENT_BUS.addListener(TrainAnnouncementPlayer::tick); registered = true; }
        String phase = p.arrival() ? "arrival" : "next_stop";
        List<String> clips = new ArrayList<>();
        if (p.gong() && exists("gong")) clips.add("gong");
        if (p.side().equals("delay")) {
            if (!exists("signal_delay")) { CreateTSA.LOGGER.warn("Missing TSA audio: signal_delay"); return; }
            clips.add("signal_delay");
        } else if (p.complete()) {
            String full = StationAudioResolver.resolve(p.station(), true, phase, TrainAnnouncementPlayer::exists);
            if (full == null) { CreateTSA.LOGGER.warn("Missing TSA complete audio for station {} ({})", p.station(), phase); return; }
            clips.add(full);
        } else {
            String station = StationAudioResolver.resolve(p.station(), false, phase, TrainAnnouncementPlayer::exists);
            if (!exists(phase) || station == null) { CreateTSA.LOGGER.warn("Missing TSA audio: {} or stations/{} (including prefixes)", phase, p.station()); return; }
            clips.add(phase); clips.add(station);
        }
        if (p.arrival() && List.of("left", "right", "both").contains(p.side()) && exists("exit_" + p.side())) clips.add("exit_" + p.side());
        var queue = QUEUES.computeIfAbsent(p.train(), k -> new ArrayDeque<>());
        if (queue.size() < 2) queue.add(new Sequence(mc.level, p, new ArrayDeque<>(clips)));
    }
    private static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        var it = QUEUES.values().iterator();
        while (it.hasNext()) {
            var queue = it.next();
            var seq = queue.peek();
            if (seq == null) { it.remove(); continue; }
            if (mc.level != seq.world || mc.player == null) {
                if (seq.active != null) mc.getSoundManager().stop(seq.active);
                it.remove(); continue;
            }
            if (seq.active != null) {
                if (++seq.age < 5 || mc.getSoundManager().isActive(seq.active)) continue;
                seq.active = null;
            }
            if (seq.clips.isEmpty()) { queue.remove(); continue; }
            seq.active = new MovingSound(seq, seq.clips.remove()); seq.age = 0;
            mc.getSoundManager().play(seq.active);
        }
    }
    private static final class Sequence {
        final ClientLevel world; final TrainAnnouncementPacket packet; final ArrayDeque<String> clips;
        MovingSound active; int age;
        Sequence(ClientLevel world, TrainAnnouncementPacket packet, ArrayDeque<String> clips) { this.world=world; this.packet=packet; this.clips=clips; }
    }
    private static final class MovingSound extends AbstractTickableSoundInstance {
        final Sequence seq;
        MovingSound(Sequence seq, String path) {
            super(SoundEvent.createVariableRangeEvent(id(path)), SoundSource.BLOCKS, RandomSource.create());
            this.seq=seq; this.pitch=1; this.looping=false; this.relative=false; this.attenuation=SoundInstance.Attenuation.NONE;
            updatePosition();
        }
        @Override public boolean canStartSilent() { return true; }
        private void updatePosition() {
            Vec3 listener = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double best = Double.POSITIVE_INFINITY; Vec3 source = listener;
            for (int id : seq.packet.entities()) {
                var entity = seq.world.getEntity(id);
                if (!(entity instanceof com.simibubi.create.content.trains.entity.CarriageContraptionEntity) || !entity.isAlive()) continue;
                AABB b = entity.getBoundingBox();
                Vec3 closest = new Vec3(Math.max(b.minX, Math.min(b.maxX, listener.x)), Math.max(b.minY, Math.min(b.maxY, listener.y)), Math.max(b.minZ, Math.min(b.maxZ, listener.z)));
                double d = closest.distanceTo(listener);
                if (d < best) { best=d; source=closest; }
            }
            x=source.x; y=source.y; z=source.z;
            double range = Math.max(2, seq.packet.range());
            double t = Math.max(0, Math.min(1, (best-2)/(range-2 > 0 ? range-2 : 1)));
            volume = (float)(Math.max(0, Math.min(1, seq.packet.volume())) * (1-Math.pow(t,1.5)));
        }
        @Override public void tick() {
            if (Minecraft.getInstance().level != seq.world) { stop(); return; }
            updatePosition();
        }
    }
}
