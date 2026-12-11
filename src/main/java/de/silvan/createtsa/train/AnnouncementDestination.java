package de.silvan.createtsa.train;

import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import java.util.List;

public final class AnnouncementDestination extends DestinationInstruction {
    public static final ResourceLocation MODULAR = ResourceLocation.fromNamespaceAndPath("create_tsa", "destination_modular");
    public static final ResourceLocation COMPLETE = ResourceLocation.fromNamespaceAndPath("create_tsa", "destination_complete");
    private final boolean complete;
    public AnnouncementDestination(boolean complete) { this.complete = complete; }
    @Override public ResourceLocation getId() { return complete ? COMPLETE : MODULAR; }
    public boolean complete() { return complete; }
    public String side() {
        return switch (data.getInt("ExitSide")) { case 1 -> "left"; case 2 -> "right"; case 3 -> "both"; default -> "none"; };
    }
    @Override public List<Component> getTitleAs(String type) {
        return List.of(Component.translatable("create_tsa.schedule.instruction." + getId().getPath()), Component.literal(getFilter()));
    }
    @Override @OnlyIn(Dist.CLIENT)
    public void initConfigurationWidgets(ModularGuiLineBuilder builder) {
        builder.addTextInput(0, 80, (e, t) -> modifyEditBox(e), "Text");
        builder.addSelectionScrollInput(84, 37, (i, l) -> i.forOptions(List.of(
            Component.translatable("create_tsa.side.none"), Component.translatable("create_tsa.side.left"),
            Component.translatable("create_tsa.side.right"), Component.translatable("create_tsa.side.both")))
            .titled(Component.translatable("create_tsa.side.title")), "ExitSide");
    }
}
