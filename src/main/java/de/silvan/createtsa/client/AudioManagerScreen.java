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
    private EditBox search, path, station;
    private String searchText="", pathText="", stationText="", selected="";
    private int category, offset, perPage, seen=-1;
    private boolean previewTab, complete, arrival, delay, gong=true, lastBusy;
    private String side="none";
    private List<String> visible=List.of();
    private final List<Button> rows=new ArrayList<>();
    private Button upload, rename, delete, play, sequence, previous, next, sync;
    private int left,w,listTop,listBottom,detailX,detailW,listW,footer;
    private boolean wide;
    private static final String[] CATS={"all","departure","parts","stations","complete"};

    public AudioManagerScreen(){super(Component.literal("TSA Audio Manager"));}
    private Component tr(String key,Object... args){return Component.translatable("gui.create_tsa.audio."+key,args);}
    private Button button(Component text,int x,int y,int width,int h,Runnable action){
        return addRenderableWidget(Button.builder(text,b->action.run()).bounds(x,y,width,h).build());
    }
    private EditBox field(int x,int y,int width,int max,String value,String label,java.util.function.Consumer<String> change){
        EditBox b=new EditBox(font,x,y,width,18,tr(label)); b.setMaxLength(max); b.setValue(value);
        b.setHint(tr(label)); b.setResponder(change); return addRenderableWidget(b);
    }
    @Override protected void init(){
        search=path=station=null; rows.clear(); upload=rename=delete=play=sequence=previous=next=null;
        w=Math.min(width-12,600); left=(width-w)/2; footer=height-34;
        int half=(w-4)/2;
        button(tr("files"),left,20,half,18,()->{previewTab=false;rebuildWidgets();}).active=previewTab;
        button(tr("preview"),left+half+4,20,w-half-4,18,()->{previewTab=true;rebuildWidgets();}).active=!previewTab;
        int third=(w-8)/3;
        sync=button(tr("sync"),left,footer,third,18,()->send(empty(REQUEST)));
        button(tr("stop"),left+third+4,footer,third,18,()->{ClientAudioManager.stopPreview();ClientAudioManager.status=tr("stopped").getString();});
        button(tr("close"),left+2*(third+4),footer,w-2*(third+4),18,this::onClose);
        if(height<224 || w<220) return;
        if(previewTab) initPreview(); else initFiles();
        refresh();
    }
    private void initFiles(){
        wide=w>=340; listW=wide?(w-8)*55/100:w;
        detailX=wide?left+listW+8:left; detailW=wide?w-listW-8:w;
        search=field(left,42,listW,180,searchText,"search",v->{searchText=v;offset=0;refresh();});
        button(tr("category",tr("cat."+CATS[category])),left,62,listW,18,()->{category=(category+1)%CATS.length;offset=0;rebuildWidgets();});
        listTop=82;
        int detailTop=wide?42:Math.max(listTop+22,footer-70);
        listBottom=wide?footer-23:detailTop-2;
        perPage=Math.max(1,(listBottom-listTop)/18);
        for(int i=0;i<perPage;i++){
            final int index=i;
            rows.add(button(Component.empty(),left,listTop+i*18,listW,18,()->{
                int at=offset+index; if(at<visible.size()){selected=visible.get(at);pathText=selected;path.setValue(selected);refresh();}
            }));
        }
        int navY=listTop+perPage*18;
        // In compact mode navigation is available via the mouse wheel.
        if(wide){previous=button(Component.literal("<"),left,navY,24,18,()->{offset-=perPage;refresh();});next=button(Component.literal(">"),left+listW-24,navY,24,18,()->{offset+=perPage;refresh();});}
        int y=wide?detailTop+46:detailTop;
        path=field(detailX,y+10,detailW,180,pathText,"target",v->pathText=v);
        int h=(detailW-4)/2;
        upload=button(tr("import"),detailX,y+30,h,18,this::choose);
        play=button(tr("play"),detailX+h+4,y+30,detailW-h-4,18,()->ClientAudioManager.play(List.of(selected)));
        rename=button(tr("rename"),detailX,y+50,h,18,this::rename);
        delete=button(tr("delete"),detailX+h+4,y+50,detailW-h-4,18,this::confirmDelete);
    }
    private void initPreview(){
        int half=(w-4)/2;
        station=field(left,51,w,100,stationText,"station_hint",v->stationText=v);
        station.setEditable(!delay);
        button(tr(complete?"complete":"modular"),left,72,half,18,()->{complete=!complete;rebuildWidgets();}).active=!delay;
        button(tr(delay?"delay":arrival?"arrival":"next_stop"),left+half+4,72,w-half-4,18,()->{if(delay){delay=false;arrival=false;}else if(arrival){delay=true;}else arrival=true;rebuildWidgets();});
        button(tr("side",tr("side."+side)),left,92,half,18,()->{var sides=List.of("none","left","right","both");side=sides.get((sides.indexOf(side)+1)%4);rebuildWidgets();}).active=arrival&&!delay;
        button(tr(gong?"gong_on":"gong_off"),left+half+4,92,w-half-4,18,()->{gong=!gong;rebuildWidgets();});
        sequence=button(tr("play_preview"),left,footer-20,w,18,this::preview);
    }
    private boolean categoryMatches(String p){return switch(CATS[category]){case "departure"->p.equals("departure.ogg");case "parts"->p.startsWith("announcements/")&&!p.startsWith("announcements/stations/")&&!p.startsWith("announcements/complete/");case "stations"->p.startsWith("announcements/stations/");case "complete"->p.startsWith("announcements/complete/");default->true;};}
    private void refresh(){
        boolean busy=ClientAudioManager.busy(); seen=ClientAudioManager.revision;lastBusy=busy;
        if(sync!=null)sync.active=!busy;
        if(previewTab){if(sequence!=null)sequence.active=!busy;return;}
        if(path==null||rows.size()!=perPage)return;
        var files=ClientAudioManager.files();
        visible=files.stream().filter(this::categoryMatches).filter(p->p.contains(searchText.toLowerCase(Locale.ROOT))).toList();
        offset=Math.max(0,Math.min(offset,Math.max(0,visible.size()-perPage)));
        if(!files.contains(selected))selected="";
        for(int i=0;i<rows.size();i++){
            int at=offset+i;Button b=rows.get(i);b.visible=at<visible.size();
            if(b.visible){String p=visible.get(at);String name=p.startsWith("announcements/")?p.substring(14):p;
                b.setMessage(Component.literal(font.plainSubstrByWidth((p.equals(selected)?"> ":"  ")+(ClientAudioManager.managed.contains(p)?"[S] ":"[B] ")+name,listW-10)));}
        }
        if(previous!=null)previous.active=offset>0;if(next!=null)next.active=offset+perPage<visible.size();
        boolean edit=ClientAudioManager.admin&&!busy;upload.active=edit;
        rename.active=delete.active=edit&&ClientAudioManager.managed.contains(selected);
        play.active=!busy&&files.contains(selected);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(path!=null&&!previewTab&&x>=left&&x<left+listW&&y>=listTop&&y<listTop+perPage*18&&vertical!=0){offset+=vertical>0?-1:1;refresh();return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void tick(){if(seen!=ClientAudioManager.revision||lastBusy!=ClientAudioManager.busy())refresh();}
    private void choose(){String dest=path.getValue().trim();if(!AudioRules.validPath(dest)){ClientAudioManager.status=tr("invalid_path").getString();return;}
        try(MemoryStack stack=MemoryStack.stackPush()){
            var filters=stack.mallocPointer(1);filters.put(stack.UTF8("*.ogg"));filters.flip();String file=TinyFileDialogs.tinyfd_openFileDialog(tr("choose").getString(),"",filters,"OGG Audio",false);if(file==null)return;
            byte[] b;try(var in=Files.newInputStream(Path.of(file))){b=AudioRules.readLimited(in);}if(ClientAudioManager.managed.contains(dest)||ClientAudioManager.files().contains(dest)){minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok->{minecraft.setScreen(this);if(ok)ClientAudioManager.upload(dest,b);},tr("replace_confirm"),Component.literal(dest)));}else ClientAudioManager.upload(dest,b);
        }catch(Exception ex){ClientAudioManager.status=tr("import_failed",ex.getMessage()).getString();}
    }
    private void rename(){String dest=path.getValue().trim();if(!AudioRules.validPath(dest)){ClientAudioManager.status=tr("invalid_path").getString();return;}send(new AudioManagerPacket(RENAME,selected,0,dest.getBytes(StandardCharsets.UTF_8)));}
    private void confirmDelete(){String target=selected;minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok->{minecraft.setScreen(this);if(ok)send(new AudioManagerPacket(DELETE,target,0,new byte[0]));},tr("delete_confirm"),tr("delete_note",target)));}
    private List<String> previewClips(){
        List<String> clips=new ArrayList<>();if(gong)clips.add("announcements/gong.ogg");
        if(delay){clips.add("announcements/signal_delay.ogg");return clips;}
        String id=stationText.trim();if(!id.matches("[a-z0-9_]+"))return List.of();
        String phase=arrival?"arrival":"next_stop";
        String resolved=StationAudioResolver.resolve(id,complete,phase,TrainAnnouncementPlayer::exists);
        if(!complete)clips.add("announcements/"+phase+".ogg");
        clips.add(resolved==null?"announcements/"+(complete?"complete/"+id+"/"+phase:"stations/"+id)+".ogg":"announcements/"+resolved+".ogg");
        if(arrival&&!side.equals("none"))clips.add("announcements/exit_"+side+".ogg");return clips;
    }
    private boolean available(String p){return TrainAnnouncementPlayer.exists(p.substring(14,p.length()-4));}
    private void preview(){
        List<String> clips=previewClips();if(clips.isEmpty()){ClientAudioManager.status=tr("invalid_station").getString();return;}
        for(String p:clips)if(!available(p)){ClientAudioManager.status=tr("missing",p).getString();return;}
        ClientAudioManager.play(clips);
    }
    private void label(GuiGraphics g,Component c,int x,int y,int max,int color){g.drawString(font,font.plainSubstrByWidth(c.getString(),Math.max(0,max)),x,y,color);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);g.drawCenteredString(font,title,width/2,7,0xffddb477);
        if(height<224 || w<220){g.drawCenteredString(font,tr("small"),width/2,height/2,0xffff9999);return;}
        if(previewTab){
            label(g,tr("station"),left,41,w,0xffdddddd);
            List<String> clips=previewClips();int y=113;
            for(String p:clips){if(y+9>=footer-20)break;boolean ok=available(p);label(g,Component.literal((ok?"+ ":"! ")+p.substring(14)),left,y,w,ok?0xffa8e0a0:0xffff9999);y+=10;}
        }else{
            if(wide){label(g,tr("details"),detailX,42,detailW,0xffddb477);
                label(g,Component.literal(selected.isEmpty()?tr("no_selection").getString():selected),detailX,55,detailW,0xffffffff);
                label(g,tr(selected.isEmpty()?"select_file":ClientAudioManager.managed.contains(selected)?"server_file":"base_file"),detailX,67,detailW,0xffbbbbbb);
                label(g,tr("target"),detailX,88,detailW,0xffdddddd);
                g.drawCenteredString(font,tr("count",visible.size()),left+listW/2,listTop+perPage*18+5,0xffdddddd);
                if(visible.isEmpty())label(g,tr("empty"),left,listTop+4,listW,0xffbbbbbb);
            }else label(g,tr("target"),detailX,Math.max(listTop+22,footer-70),detailW,0xffdddddd);
        }
        g.drawCenteredString(font,font.plainSubstrByWidth(ClientAudioManager.status,w),width/2,height-10,0xffffff);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){ClientAudioManager.stopPreview();super.onClose();}
    private static void send(AudioManagerPacket p){ClientAudioManager.send(p);}
}
