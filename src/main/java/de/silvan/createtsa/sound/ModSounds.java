package de.silvan.createtsa.sound;

import de.silvan.createtsa.CreateTSA;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, CreateTSA.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DEPARTURE =
            SOUNDS.register("departure", () -> SoundEvent.createFixedRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(CreateTSA.MOD_ID, "departure"),
                    64.0f));

    private ModSounds() {}
}