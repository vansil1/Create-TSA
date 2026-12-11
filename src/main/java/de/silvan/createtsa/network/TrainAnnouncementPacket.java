package de.silvan.createtsa.network;

import de.silvan.createtsa.client.TrainAnnouncementPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.UUID;

public record TrainAnnouncementPacket(UUID train, int[] entities, String station, boolean complete, boolean arrival,
        String side, boolean gong, int range, float volume) implements CustomPacketPayload {
    public static final Type<TrainAnnouncementPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("create_tsa", "train_announcement"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrainAnnouncementPacket> CODEC = new StreamCodec<>() {
        @Override public TrainAnnouncementPacket decode(RegistryFriendlyByteBuf b) {
            UUID train = b.readUUID(); int count = b.readVarInt();
            if (count < 1 || count > 128) throw new IllegalArgumentException("Invalid carriage count");
            int[] ids = new int[count]; for (int i=0; i<count; i++) ids[i] = b.readVarInt();
            return new TrainAnnouncementPacket(train, ids, b.readUtf(200), b.readBoolean(), b.readBoolean(), b.readUtf(8), b.readBoolean(), b.readVarInt(), b.readFloat());
        }
        @Override public void encode(RegistryFriendlyByteBuf b, TrainAnnouncementPacket p) {
            b.writeUUID(p.train()); b.writeVarInt(p.entities().length);
            for (int id : p.entities()) b.writeVarInt(id);
            b.writeUtf(p.station(), 200); b.writeBoolean(p.complete()); b.writeBoolean(p.arrival());
            b.writeUtf(p.side(), 8); b.writeBoolean(p.gong()); b.writeVarInt(p.range()); b.writeFloat(p.volume());
        }
    };
    @Override public Type<TrainAnnouncementPacket> type() { return TYPE; }
    public static void register(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(TYPE, CODEC, (p, ctx) -> TrainAnnouncementPlayer.accept(p));
    }
}
