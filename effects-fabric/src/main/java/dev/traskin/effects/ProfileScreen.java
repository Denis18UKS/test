package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
final class ProfileScreen extends Screen{
 private final Screen parent;private ProfileData.View view;
 private String selected="",name="",player="",skin="",status="";
 private EditBox nameBox,playerBox,skinBox;private int x,y,w,panel,px,pw,ph;
 private boolean deleteArmed;
 ProfileScreen(Screen parent,ProfileData.View v){super(Component.literal("TRASkin — профили сервера"));this.parent=parent;update(v);}
 void update(ProfileData.View v){view=v;status=v.message;if(!view.profiles.containsKey(selected))selected=view.profiles.keySet().stream().findFirst().orElse("");deleteArmed=false;if(minecraft!=null){clearWidgets();init();}}
 private ProfileData.Profile current(){return view.profiles.get(selected);}
 private ProfileData.Binding binding(){var p=current();return p==null?null:p.bindings.get(ProfileData.key(player));}
 private void action(String a,java.util.function.Consumer<ProfileData.Request> fill){var q=new ProfileData.Request();q.action=a;q.profile=selected;q.revision=view.revision;fill.accept(q);ProfileClient.send(q);}
 private void button(String text,int bx,int by,int bw,Runnable r){addRenderableWidget(Button.builder(Component.literal(text),b->r.run()).bounds(bx,by,bw,20).build());}
 private EditBox field(String value,int bx,int by,int bw,int max,java.util.function.Consumer<String> c){var b=new EditBox(font,bx,by,bw,20,Component.empty());b.setMaxLength(max);b.setValue(value);b.setResponder(c);addRenderableWidget(b);return b;}
 private void pick(String title,List<String> items,java.util.function.Consumer<String> choose){minecraft.setScreen(new ProfilePicker(this,title,items,choose));}
 private void select(String s){selected=s;player="";skin="";deleteArmed=false;}
 private void selectPlayer(String s){player=s;var b=binding();if(b!=null)skin=b.skin;}
 @Override protected void init(){
  w=Math.min(440,width-12);x=(width-w)/2;y=Math.max(5,(height-236)/2);panel=Math.min(264,w*65/100);px=x+panel+8;pw=w-panel-8;ph=Math.max(55,Math.min(126,height-y-95));
  int half=(panel-4)/2,small=(panel-8)/3;
  button(selected.isEmpty()?"Выбрать профиль":selected+" ▾",x,y+20,panel,()->pick("Профили",new ArrayList<>(view.profiles.keySet()),this::select));
  nameBox=field(name,x,y+43,panel,64,v->name=v);
  button("Создать",x,y+66,small,()->{String n=name;action("create",q->q.other=n);selected=n;});
  button("Копировать",x+small+4,y+66,small,()->{String n=name;action("copy",q->q.other=n);selected=n;});
  button(deleteArmed?"Подтвердить":"Удалить",x+2*(small+4),y+66,small,()->{if(!deleteArmed){deleteArmed=true;clearWidgets();init();}else action("delete",q->{});});
  playerBox=field(player,x,y+96,panel-64,16,v->player=v);
  button("Игроки",x+panel-60,y+96,60,()->pick("Игроки и привязки",playerNames(),this::selectPlayer));
  skinBox=field(skin,x,y+119,panel-64,64,v->skin=v);
  button("Скины",x+panel-60,y+119,60,()->pick("Библиотека скинов",view.skins,s->skin=s));
  button("Привязать",x,y+142,half,()->action("bind",q->{q.player=player;q.skin=skin;}));
  button("Отвязать",x+half+4,y+142,half,()->action("unbind",q->q.player=player));
  button("Общий эффект",x,y+165,half,()->editEffect(false));
  button("Личный эффект",x+half+4,y+165,half,()->editEffect(true));
  button("Сброс личного",x,y+188,half,()->action("individual",q->{q.player=player;q.effect=null;}));
  button("Обновить",x+half+4,y+188,half,()->action("open",q->{}));
  button("Предпросмотр",px,y+ph+24,pw,()->action("preview",q->q.skin=skin));
  button(view.personalAllowed?"Личные: вкл.":"Личные: выкл.",px,y+ph+47,pw,()->action("permission",q->q.enabled=!view.personalAllowed));
  button("Закрыть",px,y+188,pw,this::onClose);
 }
 private List<String> playerNames(){var names=new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);names.addAll(view.players);if(current()!=null)for(var b:current().bindings.values())names.add(b.player);return new ArrayList<>(names);}
 private void editEffect(boolean individual){var pr=current();if(pr==null){status="Выберите профиль";return;}var b=binding();if(individual&&b==null){status="Сначала сохраните привязку";return;}String target=player;int[] a=individual&&b.effect!=null?b.effect:pr.effect;minecraft.setScreen(new EffectScreen(ProfileData.settings(a),this,s->action(individual?"individual":"effect",q->{q.player=target;q.effect=s.snapshot();})));}
 void preview(String requested,byte[] png){if(!requested.equals(skin))return;var pr=current();var b=binding();Settings a=ProfileData.settings(b!=null&&b.effect!=null?b.effect:pr==null?null:pr.effect);status=Bridge.previewSkin(a,png)?"Предпросмотр: "+requested:"Не удалось открыть скин";}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){
  g.fill(0,0,width,height,0xf0121721);g.fill(x-4,y-4,x+w+4,Math.min(height,y+234),0xff202a3a);
  g.drawCenteredString(font,title,width/2,y,0xffffff);g.drawString(font,"Имя нового профиля",x,y+34,0xadc4dc);
  var pr=current();g.drawString(font,"Игрок / скин • привязок: "+(pr==null?0:pr.bindings.size()),x,y+87,0xadc4dc);
  g.fill(px,y+20,px+pw,y+20+ph,0xff101722);
  if(minecraft.player!=null)Bridge.render(()->EffectPlatform.model(g,px,y+20,pw,ph,mx,my,minecraft.player));
  var b=binding();if(b!=null)g.drawString(font,"Сохранён: "+font.plainSubstrByWidth(b.skin,panel-75),x,y+211,0x91e2b9);
  if(!status.isEmpty())g.drawCenteredString(font,font.plainSubstrByWidth(status,w),width/2,Math.min(height-10,y+224),0xffd989);
  super.render(g,mx,my,dt);
 }
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.setScreen(parent);}
 @Override public void removed(){Bridge.stop();super.removed();}
}
