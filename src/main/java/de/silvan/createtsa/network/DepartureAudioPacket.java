package de.silvan.createtsa.network;

import de.silvan.createtsa.CreateTSA;
import de.silvan.createtsa.client.DepartureSound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record DepartureAudioPacket(double x, double y, double z, float volume,
                                   int range, int fullRange, double exponent)
        implements CustomPacketPayload {
    public static final Type<DepartureAudioPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateTSA.MOD_ID, "departure_audio"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DepartureAudioPacket> CODEC =
            new StreamCodec<>() {
                @Override public DepartureAudioPacket decode(RegistryFriendlyByteBuf buf) {
                    return new DepartureAudioPacket(buf.readDouble(), buf.readDouble(),
                            buf.readDouble(), buf.readFloat(), buf.readVarInt(),
                            buf.readVarInt(), buf.readDouble());
                }
                @Override public void encode(RegistryFriendlyByteBuf buf, DepartureAudioPacket p) {
                    buf.writeDouble(p.x()); buf.writeDouble(p.y()); buf.writeDouble(p.z());
                    buf.writeFloat(p.volume()); buf.writeVarInt(p.range());
                    buf.writeVarInt(p.fullRange()); buf.writeDouble(p.exponent());
                }
            };
    @Override public Type<DepartureAudioPacket> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        // Handler runs on the logical client main thread in NeoForge 1.21.1.
        event.registrar("1").playToClient(TYPE, CODEC,
                (packet, context) -> DepartureSound.play(packet));
    }
}
