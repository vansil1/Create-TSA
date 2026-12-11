package de.silvan.createtsa.train;

import com.simibubi.create.content.trains.schedule.condition.ScheduledDelay;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import com.simibubi.create.content.trains.entity.Train;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;

/** A normal Create delay, explicitly selected to enable the departure warning. */
public class SignalDelayCondition extends ScheduledDelay {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("create_tsa", "signal_delay");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Pair<ItemStack, Component> getSummary() {
        return Pair.of(ItemStack.EMPTY, Component.translatable("create_tsa.schedule.condition.signal_delay.short", formatTime(true)));
    }

    @Override
    public MutableComponent getWaitingStatus(Level level, Train train, CompoundTag context) {
        int seconds = Math.max(0, (totalWaitTicks() - context.getInt("Time") + 19) / 20);
        return Component.translatable("create_tsa.schedule.condition.signal_delay.status", seconds);
    }
}
