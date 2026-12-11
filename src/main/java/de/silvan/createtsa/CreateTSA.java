package de.silvan.createtsa;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.trains.schedule.Schedule;
import de.silvan.createtsa.train.SignalDelayCondition;
import net.createmod.catnip.data.Pair;
import de.silvan.createtsa.config.TSAConfig;
import de.silvan.createtsa.sound.ModSounds;
import de.silvan.createtsa.train.DepartureSignalHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(CreateTSA.MOD_ID)
public class CreateTSA {
    public static final String MOD_ID = "create_tsa";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateTSA(IEventBus modBus, ModContainer container) {
        Schedule.CONDITION_TYPES.add(Pair.of(SignalDelayCondition.ID, SignalDelayCondition::new));
        Schedule.INSTRUCTION_TYPES.add(Pair.of(de.silvan.createtsa.train.AnnouncementDestination.MODULAR, () -> new de.silvan.createtsa.train.AnnouncementDestination(false)));
        Schedule.INSTRUCTION_TYPES.add(Pair.of(de.silvan.createtsa.train.AnnouncementDestination.COMPLETE, () -> new de.silvan.createtsa.train.AnnouncementDestination(true)));
        ModSounds.SOUNDS.register(modBus);
        modBus.addListener(de.silvan.createtsa.network.AudioManagerPacket::register);
        de.silvan.createtsa.audio.ServerAudioManager.register();
        modBus.addListener(de.silvan.createtsa.network.DepartureAudioPacket::register);
        modBus.addListener(de.silvan.createtsa.network.TrainAnnouncementPacket::register);
        container.registerConfig(ModConfig.Type.COMMON, TSAConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(DepartureSignalHandler::onServerTick);
        NeoForge.EVENT_BUS.addListener(DepartureSignalHandler::onServerStopped);
        NeoForge.EVENT_BUS.addListener(de.silvan.createtsa.train.TrainAnnouncementHandler::tick);
        NeoForge.EVENT_BUS.addListener(de.silvan.createtsa.train.TrainAnnouncementHandler::stop);
    }
}
