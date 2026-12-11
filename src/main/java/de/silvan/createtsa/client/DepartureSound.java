package de.silvan.createtsa.client;

import de.silvan.createtsa.network.DepartureAudioPacket;
import de.silvan.createtsa.sound.AttenuationCurve;
import de.silvan.createtsa.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class DepartureSound extends AbstractTickableSoundInstance {
    private final DepartureAudioPacket data;
    private final ClientLevel world;

    private DepartureSound(DepartureAudioPacket data, ClientLevel world) {
        super(ModSounds.DEPARTURE.get(), SoundSource.BLOCKS, RandomSource.create());
        this.data = data;
        this.world = world;
        this.x = data.x(); this.y = data.y(); this.z = data.z();
        this.pitch = 1.0f;
        this.looping = false;
        this.relative = false;
        // Avoid applying vanilla linear attenuation a second time.
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = targetVolume();
    }

    public static void play(DepartureAudioPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null)
            mc.getSoundManager().play(new DepartureSound(packet, mc.level));
    }

    @Override public boolean canStartSilent() { return true; }

    private float targetVolume() {
        Vec3 listener = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = listener.distanceTo(new Vec3(x, y, z));
        double gain = AttenuationCurve.gain(distance, data.range(), data.fullRange(), data.exponent());
        return (float) Math.min(1.0, data.volume() * gain);
    }

    @Override public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world || mc.player == null) { stop(); return; }
        // No restart or looping: Minecraft releases the source when the OGG ends.
        volume = targetVolume();
    }
}
