package de.silvan.createtsa.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import de.silvan.createtsa.CreateTSA;
import de.silvan.createtsa.audio.AudioRules;
import de.silvan.createtsa.network.AudioManagerPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static de.silvan.createtsa.network.AudioManagerPacket.*;

@EventBusSubscriber(modid=CreateTSA.MOD_ID,value=Dist.CLIENT)
public final class ClientAudioManager {
    static final KeyMapping KEY=new KeyMapping("TSA Audio Manager",GLFW.GLFW_KEY_J,"Create: TSA");
    static final Set<String> managed=new TreeSet<>();
    static boolean admin, syncing, reloading;
    static String status="Warte auf Server …";
    static int revision;
    private static boolean openRequested;
    @SubscribeEvent public static void commands(RegisterClientCommandsEvent e){
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("tsa")
            .then(net.minecraft.commands.Commands.literal("audio").executes(c->{openRequested=true;return 1;}))
            .then(net.minecraft.commands.Commands.literal("reload").executes(c->{send(empty(REQUEST));return 1;})));
    }
    private static Map<String,byte[]> pending;
    private static Map<String,byte[]> installed=Map.of();
    private static String key; private static int expected,total;
    private static ByteArrayOutputStream data;
    private static Path packDir;
    private static boolean finder, dirty;
    private static final ArrayDeque<AudioManagerPacket> outgoing=new ArrayDeque<>();
    private static final String PACK_ID="tsa_server_audio";
    private static final ArrayDeque<String> preview=new ArrayDeque<>();
    private static SimpleSoundInstance active; private static int age;
    @EventBusSubscriber(modid=CreateTSA.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);}
    }
    static void send(AudioManagerPacket p){if(Minecraft.getInstance().getConnection()!=null)PacketDistributor.sendToServer(p);}
    static void upload(String path,byte[] b){
        if(!admin||syncing||reloading||!outgoing.isEmpty())return;
        outgoing.add(new AudioManagerPacket(UPLOAD_BEGIN,path,b.length,new byte[0]));
        for(int i=0;i<b.length;i+=AudioRules.CHUNK)outgoing.add(new AudioManagerPacket(UPLOAD_DATA,"",0,Arrays.copyOfRange(b,i,Math.min(b.length,i+AudioRules.CHUNK))));
        outgoing.add(empty(UPLOAD_END));status="Upload läuft …";
    }
    static boolean busy(){return syncing||reloading||!outgoing.isEmpty();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        if(openRequested){openRequested=false;mc.setScreen(new AudioManagerScreen());send(empty(REQUEST));}
        while(KEY.consumeClick())if(mc.screen==null){mc.setScreen(new AudioManagerScreen());send(empty(REQUEST));}
        for(int i=0;i<4&&!outgoing.isEmpty();i++)send(outgoing.remove());
        if(active!=null){if(++age<5||mc.getSoundManager().isActive(active))return;active=null;}
        if(!preview.isEmpty()&&!reloading){String p=preview.remove();active=SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(soundId(p)),1.0f,1.0f);age=0;mc.getSoundManager().play(active);}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){
        outgoing.clear();pending=null;data=null;managed.clear();installed=Map.of();admin=false;syncing=false;status="Nicht verbunden";stopPreview();
        Path old=packDir;packDir=null;revision++;if(old!=null){dirty=true;reload(old);}
    }
    static ResourceLocation soundId(String path){return ResourceLocation.fromNamespaceAndPath("create_tsa",path.substring(0,path.length()-4));}
    static Set<String> files(){
        Set<String> result=new TreeSet<>(managed);
        Minecraft.getInstance().getResourceManager().listResources("sounds",id->id.getNamespace().equals("create_tsa")&&id.getPath().endsWith(".ogg")).keySet().forEach(id->{String p=id.getPath().substring(7);if(AudioRules.validPath(p))result.add(p);});return result;
    }
    static void stopPreview(){preview.clear();if(active!=null)Minecraft.getInstance().getSoundManager().stop(active);active=null;}
    static void play(List<String> paths){stopPreview();var sm=Minecraft.getInstance().getSoundManager();for(String p:paths){if(sm.getSoundEvent(soundId(p))==null){status="Sound fehlt: "+p;return;}}preview.addAll(paths);status="Vorschau läuft";}
    public static void accept(AudioManagerPacket p){
        try{switch(p.op()){
            case MESSAGE->{admin=p.number()==1;status=p.path();outgoing.clear();revision++;}
            case SNAP_BEGIN->{pending=new TreeMap<>();data=null;total=0;admin=p.number()==1;syncing=true;status="Server-Audios werden synchronisiert …";}
            case FILE_BEGIN->{if(pending==null||data!=null||!AudioRules.validPath(p.path())||p.number()<1||p.number()>AudioRules.MAX_FILE||total+p.number()>AudioRules.MAX_TOTAL||pending.size()>=AudioRules.MAX_FILES||pending.containsKey(p.path()))throw new IOException("Ungültiger Snapshot");key=p.path();expected=p.number();data=new ByteArrayOutputStream();}
            case FILE_DATA->{if(data==null||data.size()+p.bytes().length>expected)throw new IOException("Ungültiger Audiochunk");data.writeBytes(p.bytes());}
            case FILE_END->{if(data==null||data.size()!=expected)throw new IOException("Datei unvollständig");byte[] b=data.toByteArray();if(!AudioRules.validOgg(b))throw new IOException("Ungültige OGG-Datei");pending.put(key,b);total+=b.length;data=null;}
            case SNAP_END->{if(pending==null||data!=null)throw new IOException("Snapshot unvollständig");apply(pending);pending=null;syncing=false;}
            default -> { }
        }}catch(IOException|RuntimeException ex){pending=null;data=null;syncing=false;status="Audio-Sync fehlgeschlagen: "+ex.getMessage();CreateTSA.LOGGER.warn(status,ex);}
    }
    private static void apply(Map<String,byte[]> files)throws IOException{
        if(installed.keySet().equals(files.keySet()) && files.entrySet().stream().allMatch(e->Arrays.equals(e.getValue(),installed.get(e.getKey())))){status="Server-Audios bereit ("+managed.size()+")";revision++;return;}
        Path fresh=null;
        if(!files.isEmpty()){
            fresh=Files.createTempDirectory("tsa-server-audio-");
            try{
                Files.writeString(fresh.resolve("pack.mcmeta"),"{\"pack\":{\"pack_format\":34,\"description\":\"TSA server audio\"}}");
                Path assets=fresh.resolve("assets/create_tsa");JsonObject definitions=new JsonObject();
                for(var entry:files.entrySet()){
                    String path=entry.getKey();Path dest=assets.resolve("sounds").resolve(path);Files.createDirectories(dest.getParent());Files.write(dest,entry.getValue());
                    JsonObject definition=new JsonObject();definition.addProperty("replace",true);if(path.equals("departure.ogg"))definition.addProperty("subtitle","subtitles.create_tsa.departure");
                    JsonObject sound=new JsonObject();sound.addProperty("name",soundId(path).toString());sound.addProperty("stream",false);JsonArray list=new JsonArray();list.add(sound);definition.add("sounds",list);definitions.add(soundId(path).getPath(),definition);
                }
                Files.writeString(assets.resolve("sounds.json"),definitions.toString());
            }catch(IOException ex){cleanup(fresh);throw ex;}
        }
        Path old=packDir;packDir=fresh;installed=new TreeMap<>(files);managed.clear();managed.addAll(files.keySet());revision++;dirty=true;reload(old);
    }
    private static final List<Path> retired=new ArrayList<>();
    private static void reload(Path old){
        if(old!=null)retired.add(old);if(reloading)return;
        var mc=Minecraft.getInstance();var repo=mc.getResourcePackRepository();
        if(!finder){repo.addPackFinder(accept->{if(packDir==null)return;Pack pack=Pack.readMetaAndCreate(new PackLocationInfo(PACK_ID,Component.literal("TSA Server Audio"),PackSource.DEFAULT,Optional.empty()),new PathPackResources.PathResourcesSupplier(packDir),PackType.CLIENT_RESOURCES,new PackSelectionConfig(true,Pack.Position.TOP,true));if(pack!=null)accept.accept(pack);});finder=true;}
        dirty=false;reloading=true;stopPreview();status="Ressourcen werden neu geladen …";repo.reload();
        mc.reloadResourcePacks().whenComplete((v,error)->mc.execute(()->{reloading=false;revision++;if(dirty){reload(null);return;}if(error==null){for(Path p:retired)cleanup(p);retired.clear();status="Server-Audios bereit ("+managed.size()+")";}else{status="Ressourcenreload fehlgeschlagen";CreateTSA.LOGGER.error(status,error);}}));
    }
    private static void cleanup(Path p){try(var walk=Files.walk(p)){for(Path x:walk.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(x);}catch(IOException ex){CreateTSA.LOGGER.debug("TSA cache cleanup",ex);}}
    private ClientAudioManager(){}
}
