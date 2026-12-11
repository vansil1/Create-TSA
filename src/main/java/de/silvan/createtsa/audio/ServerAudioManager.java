package de.silvan.createtsa.audio;

import de.silvan.createtsa.CreateTSA;
import de.silvan.createtsa.network.AudioManagerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static de.silvan.createtsa.network.AudioManagerPacket.*;

public final class ServerAudioManager {
    private static final TreeMap<String,byte[]> library=new TreeMap<>();
    private static final Map<UUID,Upload> uploads=new HashMap<>();
    private static final Map<UUID,Transfer> transfers=new HashMap<>();
    private static final Map<UUID,Long> requests=new HashMap<>();
    private static Path root;
    private static long tick;
    private record Upload(String path,int size,ByteArrayOutputStream data,long started) {}
    private static final class Transfer {
        final Iterator<Map.Entry<String,byte[]>> files;
        final boolean admin; boolean started; Map.Entry<String,byte[]> file; int offset;
        Transfer(boolean admin){this.admin=admin;files=new TreeMap<>(library).entrySet().iterator();}
        AudioManagerPacket next(){
            if(!started){started=true;return new AudioManagerPacket(SNAP_BEGIN,"",admin?1:0,new byte[0]);}
            if(file==null){if(!files.hasNext())return empty(SNAP_END);file=files.next();offset=0;return new AudioManagerPacket(FILE_BEGIN,file.getKey(),file.getValue().length,new byte[0]);}
            byte[] b=file.getValue();
            if(offset==b.length){file=null;return empty(FILE_END);}
            int n=Math.min(AudioRules.CHUNK,b.length-offset);byte[] part=Arrays.copyOfRange(b,offset,offset+n);offset+=n;return new AudioManagerPacket(FILE_DATA,"",0,part);
        }
    }
    public static void register(){var bus=NeoForge.EVENT_BUS;bus.addListener(ServerAudioManager::start);bus.addListener(ServerAudioManager::stop);bus.addListener(ServerAudioManager::join);bus.addListener(ServerAudioManager::leave);bus.addListener(ServerAudioManager::tick);}
    private static void start(ServerStartedEvent e){
        root=e.getServer().getWorldPath(LevelResource.ROOT).resolve("create_tsa/audio"); library.clear();tick=0;
        try{Files.createDirectories(root);try(var paths=Files.walk(root)){for(Path p:paths.filter(x->Files.isRegularFile(x,LinkOption.NOFOLLOW_LINKS)).sorted().toList()){
            String key=root.relativize(p).toString().replace('\\','/');if(!AudioRules.validPath(key))continue;
            try(var in=Files.newInputStream(p)){byte[] b=AudioRules.readLimited(in);if(fits(key,b.length))library.put(key,b);else CreateTSA.LOGGER.warn("TSA audio limit: {}",key);}catch(IOException ex){CreateTSA.LOGGER.warn("TSA invalid audio: {}",key);}
        }}}catch(IOException ex){CreateTSA.LOGGER.error("TSA audio directory",ex);}
    }
    private static void stop(ServerStoppedEvent e){root=null;library.clear();uploads.clear();transfers.clear();requests.clear();}
    private static boolean admin(ServerPlayer p){return p.hasPermissions(2);}
    private static void join(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)sync(p);}
    private static void leave(PlayerEvent.PlayerLoggedOutEvent e){UUID id=e.getEntity().getUUID();uploads.remove(id);transfers.remove(id);requests.remove(id);}
    private static void sync(ServerPlayer p){transfers.put(p.getUUID(),new Transfer(admin(p)));}
    private static void broadcast(MinecraftServer server){for(var p:server.getPlayerList().getPlayers())sync(p);}
    private static void message(ServerPlayer p,String text){PacketDistributor.sendToPlayer(p,new AudioManagerPacket(MESSAGE,text,admin(p)?1:0,new byte[0]));}
    private static void tick(ServerTickEvent.Post e){tick++;uploads.values().removeIf(u->tick-u.started()>1200);var it=transfers.entrySet().iterator();while(it.hasNext()){
        var entry=it.next();var p=e.getServer().getPlayerList().getPlayer(entry.getKey());if(p==null){it.remove();continue;}
        for(int i=0;i<8;i++){var packet=entry.getValue().next();PacketDistributor.sendToPlayer(p,packet);if(packet.op()==SNAP_END){it.remove();break;}}
    }}
    private static boolean fits(String key,int size){long total=size;for(var e:library.entrySet())if(!e.getKey().equals(key))total+=e.getValue().length;return total<=AudioRules.MAX_TOTAL && (library.containsKey(key)||library.size()<AudioRules.MAX_FILES);}
    private static Path path(String key)throws IOException{if(root==null||!AudioRules.validPath(key))throw new IOException("Ungültiger Audiopfad");Path p=root.resolve(key);for(Path x=p;x!=null&&x.startsWith(root);x=x.getParent())if(Files.isSymbolicLink(x))throw new IOException("Symbolische Links nicht erlaubt");return p;}
    private static void save(String key,byte[] b)throws IOException{Path p=path(key);Files.createDirectories(p.getParent());Path tmp=Files.createTempFile(p.getParent(),"tsa-",".tmp");try{Files.write(tmp,b);Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tmp);}library.put(key,b);}
    public static void accept(ServerPlayer p,AudioManagerPacket packet){
        UUID id=p.getUUID();int op=packet.op();String key=packet.path();
        if(op==REQUEST){long last=requests.getOrDefault(id,-100L);if(tick-last>=40){requests.put(id,tick);sync(p);}return;}
        if(!admin(p)){uploads.remove(id);message(p,"Keine Berechtigung (OP-Level 2 erforderlich).");return;}
        try{switch(op){
            case UPLOAD_BEGIN->{if(!AudioRules.validPath(key)||packet.number()<1||packet.number()>AudioRules.MAX_FILE||!fits(key,packet.number()))throw new IOException("Datei oder Speicherlimit ungültig");uploads.put(id,new Upload(key,packet.number(),new ByteArrayOutputStream(),tick));}
            case UPLOAD_DATA->{Upload u=uploads.get(id);if(u==null||u.data().size()+packet.bytes().length>u.size())throw new IOException("Ungültiger Upload");u.data().writeBytes(packet.bytes());}
            case UPLOAD_END->{Upload u=uploads.remove(id);if(u==null||u.data().size()!=u.size()||!fits(u.path(),u.size()))throw new IOException("Upload unvollständig oder Speicher voll");byte[] b=u.data().toByteArray();if(!AudioRules.validOgg(b))throw new IOException("Nur Mono OGG Vorbis (8–48 kHz)");save(u.path(),b);message(p,"Gespeichert: "+u.path());broadcast(Objects.requireNonNull(p.getServer()));}
            case DELETE->{if(!library.containsKey(key))throw new IOException("Keine Serverdatei");Files.delete(path(key));library.remove(key);message(p,"Gelöscht: "+key);broadcast(Objects.requireNonNull(p.getServer()));}
            case RENAME->{String to=new String(packet.bytes(),StandardCharsets.UTF_8);if(!library.containsKey(key)||!AudioRules.validPath(to)||library.containsKey(to))throw new IOException("Ziel ungültig oder vorhanden");Path dest=path(to);Files.createDirectories(dest.getParent());Files.move(path(key),dest);library.put(to,library.remove(key));message(p,"Umbenannt: "+to);broadcast(Objects.requireNonNull(p.getServer()));}
            default -> { }
        }}catch(IOException|RuntimeException ex){uploads.remove(id);message(p,"Audioaktion fehlgeschlagen: "+String.valueOf(ex.getMessage()).substring(0,Math.min(350,String.valueOf(ex.getMessage()).length())));}
    }
    private ServerAudioManager(){}
}
