package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.*;
final class EffectScreen extends Screen {
 private Settings draft=Settings.active.copy();
 private Screen parent;
 private java.util.function.Consumer<Settings> onSave;
 private EditBox primary,secondary;
 private int left,top,panel,w,previewX,previewW,previewH;
 private String status="";
 EffectScreen(){super(Component.literal("TRASkin — трансформации"));}
 EffectScreen(Settings initial,Screen parent,java.util.function.Consumer<Settings> save){this();draft=initial.copy();this.parent=parent;onSave=save;}
 private Component txt(String s){return Component.literal(s);}
 @Override protected void init(){
  w=Math.min(360,width-12);left=(width-w)/2;top=Math.max(8,(height-226)/2);panel=Math.min(188,w*57/100);previewX=left+panel+8;previewW=w-panel-8;previewH=Math.max(70,Math.min(152,height-top-66));
  int x=left,y=top+20;
  addRenderableWidget(Button.builder(txt(Settings.STYLES[draft.style]+" ▾"),b->{if(colors())minecraft.setScreen(new StyleScreen(this,draft));}).bounds(x,y,panel,20).build());y+=23;
  addRenderableWidget(Button.builder(txt("Направление: "+Settings.DIRECTIONS[draft.direction+1]),b->{draft.direction=draft.direction==2?-1:draft.direction+1;b.setMessage(txt("Направление: "+Settings.DIRECTIONS[draft.direction+1]));}).bounds(x,y,panel,20).build());y+=23;
  addRenderableWidget(new Slider(x,y,panel,draft.glow/255.,v->draft.glow=(int)Math.round(v*255),v->"Свечение: "+Math.round(v*100)+"%"));y+=23;
  addRenderableWidget(new Slider(x,y,panel,draft.intensity/255.,v->draft.intensity=(int)Math.round(v*255),v->"Интенсивность: "+Math.round(v*100)+"%"));y+=23;
  addRenderableWidget(new Slider(x,y,panel,draft.duration==0?0:draft.duration/5000.,v->draft.duration=v<.05?0:Math.max(500,(int)Math.round(v*50)*100),v->v<.05?"Длительность: сервер":"Длительность: "+String.format(java.util.Locale.ROOT,"%.1f",Math.max(.5,Math.round(v*50)/10.))+" с"));y+=23;
  int half=(panel-4)/2;
  primary=new EditBox(font,x,y+9,half,18,txt("Основной цвет"));primary.setMaxLength(7);primary.setValue(hex(draft.primary));primary.setResponder(v->{if(valid(v))draft.primary=parse(v);});addRenderableWidget(primary);
  secondary=new EditBox(font,x+half+4,y+9,half,18,txt("Второй цвет"));secondary.setMaxLength(7);secondary.setValue(hex(draft.secondary));secondary.setResponder(v->{if(valid(v))draft.secondary=parse(v);});addRenderableWidget(secondary);y+=31;
  addRenderableWidget(Button.builder(txt("Доп. молнии: "+(draft.lightning?"да":"нет")),b->{draft.lightning=!draft.lightning;b.setMessage(txt("Доп. молнии: "+(draft.lightning?"да":"нет")));}).bounds(x,y,panel,20).build());
  int bottom=Math.min(height-22,top+205);
  addRenderableWidget(Button.builder(txt("Сохранить"),b->{if(!colors())return;try{if(onSave!=null)onSave.accept(draft.copy());else if(!Bridge.serverSave.apply(draft.copy()))Settings.save(draft);status="Сохранено";onClose();}catch(Exception e){status="Ошибка сохранения";}}).bounds(x,bottom,half,20).build());
  addRenderableWidget(Button.builder(txt("Отмена"),b->onClose()).bounds(x+half+4,bottom,half,20).build());
  addRenderableWidget(Button.builder(txt("Предпросмотр"),b->{if(colors())status=Bridge.preview(draft)?"Пробный костюм":"Нужен мир и загруженный шейдер";}).bounds(previewX,top+previewH+24,previewW,20).build());
 }
 void chooseStyle(int style){if(style!=draft.style)draft.preset(style);}
 private boolean colors(){if(!valid(primary.getValue())||!valid(secondary.getValue())){status="Цвет: #RRGGBB";return false;}return true;}
 private static boolean valid(String s){return s.matches("#?[0-9a-fA-F]{6}");}
 private static int parse(String s){return Integer.parseInt(s.replace("#",""),16);}
 private static String hex(int i){return String.format(java.util.Locale.ROOT,"#%06X",i&0xffffff);}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){
  g.fill(0,0,width,height,0xe0121721);g.fill(left-4,top-4,left+w+4,Math.min(height,top+229),0xff202a3a);
  g.drawCenteredString(font,title,width/2,top,0xffffff);
  int y=top+20+5*23;g.drawString(font,"Цвет 1",left,y,0xbfcce0);g.drawString(font,"Цвет 2",left+(panel+4)/2,y,0xbfcce0);
  g.fill(previewX,top+20,previewX+previewW,top+20+previewH,0xff101722);
  if(minecraft!=null&&minecraft.player!=null){
   Bridge.render(()->EffectPlatform.model(g,previewX,top+20,previewW,previewH,mx,my,minecraft.player));
  }else g.drawCenteredString(font,"Войдите в мир",previewX+previewW/2,top+40,0xffffff);
  g.drawCenteredString(font,onSave!=null?"Эффект профиля":Bridge.serverConnected.getAsBoolean()?"Настройки сервера":"Только ваш клиент",previewX+previewW/2,Math.min(height-11,top+previewH+48),0xbfcce0);
  if(!status.isEmpty())g.drawCenteredString(font,status,width/2,Math.min(height-10,top+195),0xffdf83);
  super.render(g,mx,my,delta);
 }
 @Override public void onClose(){if(parent!=null)minecraft.setScreen(parent);else super.onClose();}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void removed(){Bridge.stop();super.removed();}
 private static final class Slider extends AbstractSliderButton {
  private final DoubleConsumer change; private final DoubleFunction<String> label;
  Slider(int x,int y,int w,double v,DoubleConsumer c,DoubleFunction<String> l){super(x,y,w,20,Component.empty(),v);change=c;label=l;updateMessage();}
  @Override protected void updateMessage(){if(label!=null)setMessage(Component.literal(label.apply(value)));}
  @Override protected void applyValue(){if(change!=null)change.accept(value);}
 }
}
