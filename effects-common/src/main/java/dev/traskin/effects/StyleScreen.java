package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
final class StyleScreen extends Screen {
 private final EffectScreen parent;private final Settings draft;
 private EditBox query;private final List<Button> entries=new ArrayList<>();
 private Button back,next;private int page,rows,cols;private String filter;
 private List<Integer> ids=List.of();
 StyleScreen(EffectScreen parent,Settings draft){super(Component.literal("Библиотека трансформаций"));this.parent=parent;this.draft=draft;LibraryState.load();page=LibraryState.page;filter=LibraryState.query;}
 @Override protected void init(){
  int w=Math.min(410,width-12),x=(width-w)/2;
  cols=w>=240?2:1;rows=Math.max(1,Math.min(4,(height-89)/23));
  query=new EditBox(font,x,25,w-25,20,Component.literal("Поиск по названию"));query.setMaxLength(96);query.setValue(filter);addRenderableWidget(query);
  addRenderableWidget(Button.builder(Component.literal("×"),b->query.setValue("")).bounds(x+w-21,25,21,20).build());
  int cell=(w-(cols-1)*4)/cols;
  entries.clear();
  for(int i=0;i<rows*cols;i++){
   final int slot=i;
   entries.add(addRenderableWidget(Button.builder(Component.empty(),b->{int idx=page*rows*cols+slot;if(idx<ids.size()){parent.chooseStyle(ids.get(idx));onClose();}}).bounds(x+(i%cols)*(cell+4),50+(i/cols)*23,cell,20).build()));
  }
  back=addRenderableWidget(Button.builder(Component.literal("‹"),b->{page--;refresh();remember();}).bounds(x,height-24,36,20).build());
  next=addRenderableWidget(Button.builder(Component.literal("›"),b->{page++;refresh();remember();}).bounds(x+40,height-24,36,20).build());
  addRenderableWidget(Button.builder(Component.literal("Назад"),b->onClose()).bounds(x+w-70,height-24,70,20).build());
  query.setResponder(s->{filter=s;page=0;refresh();});refresh();
  setInitialFocus(query);
 }
 private static String norm(String x){return x.toLowerCase(Locale.ROOT).replace('ё','е').replace('-',' ').replace('_',' ').trim();}
 private List<Integer> matches(){var list=new ArrayList<Integer>();String q=norm(filter);for(int i=0;i<Settings.STYLES.length;i++){String names=norm(Settings.STYLES[i]+" "+Settings.EN[i]+" "+Settings.RU[i]);boolean ok=true;for(String term:q.split("\\s+"))if(!names.contains(term)){ok=false;break;}if(ok)list.add(i);}return list;}
 private void refresh(){ids=matches();int cap=rows*cols;page=Math.max(0,Math.min(page,Math.max(0,(ids.size()-1)/cap)));for(int i=0;i<entries.size();i++){Button b=entries.get(i);int k=page*cap+i;b.visible=k<ids.size();b.active=b.visible;if(b.visible){int id=ids.get(k);b.setMessage(Component.literal((id==draft.style?"✓ ":"")+Settings.STYLES[id]));b.setTooltip(Tooltip.create(Component.literal(Settings.EN[id]+" — "+Settings.RU[id])));}}back.active=page>0;next.active=(page+1)*cap<ids.size();}
 private void remember(){LibraryState.save(filter,page);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xf0121721);g.drawCenteredString(font,title,width/2,8,0xffffff);if(ids.isEmpty())g.drawCenteredString(font,"Ничего не найдено",width/2,60,0xcbd6e8);g.drawCenteredString(font,(page+1)+" / "+Math.max(1,(ids.size()+rows*cols-1)/(rows*cols))+" • "+ids.size()+"/"+Settings.STYLES.length,width/2,height-18,0xcbd6e8);super.render(g,mx,my,dt);}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.setScreen(parent);}
 @Override public void removed(){remember();super.removed();}
}
