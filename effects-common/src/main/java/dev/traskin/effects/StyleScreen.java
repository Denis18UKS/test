package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
/** Paginated searchable style library; returning preserves the editor draft. */
final class StyleScreen extends Screen {
 private final EffectScreen parent;private final Settings draft;
 private EditBox query;private final List<Button> entries=new ArrayList<>();
 private Button back,next;private int page,rows,cols;private String filter="";
 StyleScreen(EffectScreen parent,Settings draft){super(Component.literal("Библиотека трансформаций"));this.parent=parent;this.draft=draft;}
 @Override protected void init(){
  int w=Math.min(380,width-12),x=(width-w)/2;
  cols=w>=240?2:1;rows=Math.max(1,(height-78)/23);
  query=new EditBox(font,x,25,w,20,Component.literal("Поиск"));query.setValue(filter);addRenderableWidget(query);
  int cell=(w-(cols-1)*4)/cols;
  entries.clear();
  for(int i=0;i<rows*cols;i++){
   final int slot=i;
   entries.add(addRenderableWidget(Button.builder(Component.empty(),b->{var ids=matches();int idx=page*rows*cols+slot;if(idx<ids.size()){parent.chooseStyle(ids.get(idx));onClose();}}).bounds(x+(i%cols)*(cell+4),50+(i/cols)*23,cell,20).build()));
  }
  back=addRenderableWidget(Button.builder(Component.literal("‹"),b->{page--;refresh();}).bounds(x,height-24,36,20).build());
  next=addRenderableWidget(Button.builder(Component.literal("›"),b->{page++;refresh();}).bounds(x+40,height-24,36,20).build());
  addRenderableWidget(Button.builder(Component.literal("Назад"),b->onClose()).bounds(x+w-70,height-24,70,20).build());
  query.setResponder(s->{filter=s;page=0;refresh();});refresh();
 }
 private List<Integer> matches(){var list=new ArrayList<Integer>();String q=filter.toLowerCase(Locale.ROOT).trim();for(int i=0;i<Settings.STYLES.length;i++)if(Settings.STYLES[i].toLowerCase(Locale.ROOT).contains(q))list.add(i);return list;}
 private void refresh(){var ids=matches();int cap=rows*cols;page=Math.max(0,Math.min(page,Math.max(0,(ids.size()-1)/cap)));for(int i=0;i<entries.size();i++){Button b=entries.get(i);int k=page*cap+i;b.visible=k<ids.size();b.active=b.visible;if(b.visible){int id=ids.get(k);b.setMessage(Component.literal((id==draft.style?"✓ ":"")+Settings.STYLES[id]));}}back.active=page>0;next.active=(page+1)*cap<ids.size();}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xf0121721);g.drawCenteredString(font,title,width/2,8,0xffffff);g.drawCenteredString(font,(page+1)+" / "+Math.max(1,(matches().size()+rows*cols-1)/(rows*cols)),width/2,height-18,0xcbd6e8);super.render(g,mx,my,dt);}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.setScreen(parent);}
}
