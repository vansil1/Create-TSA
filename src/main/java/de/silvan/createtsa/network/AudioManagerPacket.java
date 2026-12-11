package de.silvan.createtsa.network;

import de.silvan.createtsa.audio.AudioRules;
import de.silvan.createtsa.audio.ServerAudioManager;
import de.silvan.createtsa.client.ClientAudioManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record AudioManagerPacket(int op, String path, int number, byte[] bytes) implements CustomPacketPayload {
    public static final int REQUEST=0, UPLOAD_BEGIN=1, UPLOAD_DATA=2, UPLOAD_END=3, DELETE=4, RENAME=5,
        SNAP_BEGIN=10, FILE_BEGIN=11, FILE_DATA=12, FILE_END=13, SNAP_END=14, MESSAGE=15;
    public static AudioManagerPacket empty(int op) { return new AudioManagerPacket(op,"",0,new byte[0]); }
    public static final Type<AudioManagerPacket> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("create_tsa","audio_manager"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AudioManagerPacket> CODEC=new StreamCodec<>() {
        public AudioManagerPacket decode(RegistryFriendlyByteBuf b) { return new AudioManagerPacket(b.readVarInt(),b.readUtf(512),b.readVarInt(),b.readByteArray(AudioRules.CHUNK)); }
        public void encode(RegistryFriendlyByteBuf b,AudioManagerPacket p) { b.writeVarInt(p.op);b.writeUtf(p.path,512);b.writeVarInt(p.number);b.writeByteArray(p.bytes); }
    };
    public Type<AudioManagerPacket> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent e){
        e.registrar("1").playBidirectional(TYPE,CODEC,(p,ctx)->{
            if(ctx.player() instanceof ServerPlayer player) ServerAudioManager.accept(player,p);
            else ClientAudioManager.accept(p);
        });
    }
}
