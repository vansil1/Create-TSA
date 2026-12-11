package de.silvan.createtsa.client;

import de.silvan.createtsa.audio.AudioRules;
import de.silvan.createtsa.network.AudioManagerPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.lwjgl.system.MemoryStack;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static de.silvan.createtsa.network.AudioManagerPacket.*;

public final class AudioManagerScreen extends Screen {
    private EditBox search,path,station;
    private String selected="", category="Alle",side="none";
    private boolean complete,arrival,gong=true;
    private int page,seen=-1;
    private boolean lastBusy;
    private List<String> visible=List.of();
    private final List<Button> rows=new ArrayList<>();
    private Button upload,rename,delete,play,sequence,previous,next;
    private int left,w,perPage;
    public AudioManagerScreen(){super(Component.literal("TSA Audio Manager"));}
    private Button button(String text,int x,int y,int width,Runnable action){return addRenderableWidget(Button.builder(Component.literal(text),b->action.run()).bounds(x,y,width,20).build());}
    @Override protected void init(){
        String oldSearch=search==null?"":search.getValue(),oldPath=path==null?"":path.getValue(),oldStation=station==null?"":station.getValue();
        w=Math.min(width-20,550);left=(width-w)/2;int half=(w-4)/2;
        search=new EditBox(font,left,26,w,20,Component.literal("Suche"));search.setValue(oldSearch);search.setHint(Component.literal("Dateien suchen …"));search.setResponder(v->{page=0;refresh();});addRenderableWidget(search);
        button("Kategorie: "+category,left,50,half,()->{var cats=List.of("Alle","Abfahrt","Bausteine","Stationen","Komplett");category=cats.get((cats.indexOf(category)+1)%cats.size());page=0;rebuildWidgets();});
        button("Synchronisieren",left+half+4,50,w-half-4,()->send(empty(REQUEST)));
        perPage=Math.max(1,(height-242)/22);rows.clear();for(int i=0;i<perPage;i++){final int index=i;rows.add(button("",left,74+i*22,w,()->{int at=page*perPage+index;if(at<visible.size()){selected=visible.get(at);path.setValue(selected);refresh();}}));}
        int y=70+perPage*22;previous=button("<",left,y,34,()->{page--;refresh();});next=button(">",left+w-34,y,34,()->{page++;refresh();});
        path=new EditBox(font,left,y+24,w,20,Component.literal("Zielpfad"));path.setMaxLength(180);path.setValue(oldPath);path.setHint(Component.literal("announcements/stations/olching.ogg"));addRenderableWidget(path);
        int q=(w-9)/4;upload=button("Import/Ersetzen",left,y+48,q,()->choose());rename=button("Umbenennen",left+q+3,y+48,q,()->rename());delete=button("Löschen",left+2*(q+3),y+48,q,()->confirmDelete());play=button("Abspielen",left+3*(q+3),y+48,w-3*(q+3),()->ClientAudioManager.play(List.of(selected)));
        station=new EditBox(font,left,y+72,w,20,Component.literal("Stations-ID"));station.setMaxLength(100);station.setValue(oldStation);station.setHint(Component.literal("Stations-ID für Vorschau: olching"));addRenderableWidget(station);
        int fifth=(w-12)/5;
        button(complete?"Komplett":"Modular",left,y+96,fifth,()->{complete=!complete;rebuildWidgets();});
        button(arrival?"Ankunft":"Nächster Halt",left+fifth+3,y+96,fifth,()->{arrival=!arrival;rebuildWidgets();});
        button("Seite: "+side,left+2*(fifth+3),y+96,fifth,()->{var sides=List.of("none","left","right","both");side=sides.get((sides.indexOf(side)+1)%4);rebuildWidgets();});
        button(gong?"Gong an":"Gong aus",left+3*(fifth+3),y+96,fifth,()->{gong=!gong;rebuildWidgets();});
        sequence=button("Vorschau",left+4*(fifth+3),y+96,w-4*(fifth+3),this::preview);
        button("Stopp",left,y+116,half,ClientAudioManager::stopPreview);button("Schließen",left+half+4,y+116,w-half-4,this::onClose);refresh();
    }
    private boolean categoryMatches(String p){return switch(category){case "Abfahrt"->p.equals("departure.ogg");case "Bausteine"->p.startsWith("announcements/")&&!p.startsWith("announcements/stations/")&&!p.startsWith("announcements/complete/");case "Stationen"->p.startsWith("announcements/stations/");case "Komplett"->p.startsWith("announcements/complete/");default->true;};}
    private void refresh(){if(path==null||rows.size()!=perPage||previous==null)return;visible=ClientAudioManager.files().stream().filter(this::categoryMatches).filter(p->p.contains(search.getValue().toLowerCase(Locale.ROOT))).toList();page=Math.max(0,Math.min(page,Math.max(0,(visible.size()-1)/perPage)));for(int i=0;i<rows.size();i++){int at=page*perPage+i;Button b=rows.get(i);b.visible=at<visible.size();if(b.visible){String p=visible.get(at);b.setMessage(Component.literal(font.plainSubstrByWidth((p.equals(selected)?"> ":"  ")+(ClientAudioManager.managed.contains(p)?"[Server] ":"[Basis] ")+p,w-10)));}}
        previous.active=page>0;next.active=(page+1)*perPage<visible.size();boolean edit=ClientAudioManager.admin&&!ClientAudioManager.busy();upload.active=edit;rename.active=delete.active=edit&&ClientAudioManager.managed.contains(selected);play.active=!ClientAudioManager.busy()&&ClientAudioManager.files().contains(selected);sequence.active=!ClientAudioManager.busy();seen=ClientAudioManager.revision;lastBusy=ClientAudioManager.busy();
    }
    @Override public void tick(){if(seen!=ClientAudioManager.revision||lastBusy!=ClientAudioManager.busy())refresh();}
    private void choose(){String dest=path.getValue().trim();if(!AudioRules.validPath(dest)){ClientAudioManager.status="Gültigen Zielpfad eingeben (klein, .ogg).";return;}
        try(MemoryStack stack=MemoryStack.stackPush()){
            var filters=stack.mallocPointer(1);filters.put(stack.UTF8("*.ogg"));filters.flip();String file=TinyFileDialogs.tinyfd_openFileDialog("OGG Vorbis auswählen","",filters,"OGG Audio",false);if(file==null)return;
            byte[] b;try(var in=Files.newInputStream(Path.of(file))){b=AudioRules.readLimited(in);}if(ClientAudioManager.managed.contains(dest)||ClientAudioManager.files().contains(dest)){minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok->{minecraft.setScreen(this);if(ok)ClientAudioManager.upload(dest,b);},Component.literal("Audio ersetzen?"),Component.literal(dest)));}else ClientAudioManager.upload(dest,b);
        }catch(Exception ex){ClientAudioManager.status="Import fehlgeschlagen: "+ex.getMessage();}
    }
    private void rename(){String dest=path.getValue().trim();if(!AudioRules.validPath(dest)){ClientAudioManager.status="Ungültiger Zielpfad";return;}send(new AudioManagerPacket(RENAME,selected,0,dest.getBytes(StandardCharsets.UTF_8)));}
    private void confirmDelete(){String target=selected;minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok->{minecraft.setScreen(this);if(ok)send(new AudioManagerPacket(DELETE,target,0,new byte[0]));},Component.literal("Serverdatei löschen?"),Component.literal(target+" (Basisdatei kann wieder erscheinen)")));}
    private void preview(){String id=station.getValue().trim();if(!id.matches("[a-z0-9_]+")){ClientAudioManager.status="Stations-ID eingeben, z. B. muenchen_hauptbahnhof";return;}String phase=arrival?"arrival":"next_stop";List<String> clips=new ArrayList<>();if(gong)clips.add("announcements/gong.ogg");String resolved=StationAudioResolver.resolve(id,complete,phase,TrainAnnouncementPlayer::exists);if(resolved==null){ClientAudioManager.status="Keine passende Stationsansage: "+id;return;}if(!complete)clips.add("announcements/"+phase+".ogg");clips.add("announcements/"+resolved+".ogg");if(arrival&&!side.equals("none"))clips.add("announcements/exit_"+side+".ogg");ClientAudioManager.play(clips);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);g.drawCenteredString(font,title,width/2,8,0xffddb477);g.drawCenteredString(font,font.plainSubstrByWidth(ClientAudioManager.status,w),width/2,height-10,0xffffff);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){ClientAudioManager.stopPreview();super.onClose();}
    private static void send(AudioManagerPacket p){ClientAudioManager.send(p);}
}
