package ru.stellmine.client;
import ru.stellmine.*;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.text.Text;
import java.nio.file.*;
import java.util.*;
public class Client implements ClientModInitializer {
 static final int GOLD=0xffe6b34c, TEAL=0xff9ad9cb, RED=0xfffa7169, WHITE=0xffe1ebe8;
 static Path path(){return MinecraftClient.getInstance().runDirectory.toPath().resolve("config/stellmine/empires.json");}
 static List<Empire> read(){try{return Stellmine.GSON.fromJson(Files.readString(path()),new TypeToken<ArrayList<Empire>>(){}.getType());}catch(Exception e){return new ArrayList<>();}}
 static void write(List<Empire> list)throws Exception{Files.createDirectories(path().getParent());Files.writeString(path(),Stellmine.GSON.toJson(list));}
 public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.currentScreen instanceof TitleScreen)c.setScreen(new Menu());});ClientPlayNetworking.registerGlobalReceiver(Stellmine.OPEN,(c,h,b,r)->{String a=b.readString(),status=b.readString();c.execute(()->{if(a.equals("empire"))c.setScreen(new Library(null,true));else if(a.equals("normal"))c.setScreen(null);else c.setScreen(new Lobby(a,status));});});}
 static abstract class Base extends Screen {
  final Screen parent; Base(String n,Screen p){super(Text.literal(n));parent=p;}
  ButtonWidget btn(String text,int x,int y,int w,int h,Runnable fn){return addDrawableChild(ButtonWidget.builder(Text.literal(text),b->fn.run()).dimensions(x,y,w,h).build());}
  @Override public void close(){client.setScreen(parent);}
  void bg(DrawContext c,int mx,int my){c.fillGradient(0,0,width,height,0xff08151d,0xff183c40);long t=System.currentTimeMillis();for(int i=0;i<160;i++){int x=Math.floorMod(i*137+(int)(t/(90+i%5*60))+mx/(8+i%4),Math.max(1,width));int y=Math.floorMod(i*73+my/(8+i%4),Math.max(1,height));c.fill(x,y,x+(i%13==0?2:1),y+1,0xff9cb9bf);}int cx=width*3/4+mx/45,cy=height/3+my/45,r=Math.max(18,height/4);for(int dy=-r;dy<=r;dy++){int dx=(int)Math.sqrt(r*r-dy*dy);int shade=40+(dy+r)*35/(2*r);c.fill(cx-dx,cy+dy,cx+dx,cy+dy+1,0xff000000|(shade<<16)|((shade+35)<<8)|(shade+45));}for(int i=-2;i<=2;i++)c.fill(cx-r-30,cy+i,cx+r+30,cy+i+1,0xff4a777b);}
  void text(DrawContext c,String s,int x,int y,int col){c.drawTextWithShadow(textRenderer,s,x,y,col);}
  @Override public void render(DrawContext c,int mx,int my,float dt){bg(c,mx,my);super.render(c,mx,my,dt);}
 }
 public static class Menu extends Base {
  public Menu(){super("STELLMINE",null);}
  @Override protected void init(){int w=Math.min(180,width-30), y=height/2-36;btn("Одиночная игра",18,y,w,20,()->client.setScreen(new SelectWorldScreen(this)));btn("Сетевая игра",18,y+24,w,20,()->client.setScreen(new MultiplayerScreen(this)));btn("Государства",18,y+48,w,20,()->client.setScreen(new Library(this,false)));btn("Настройки",18,y+72,w,20,()->client.setScreen(new OptionsScreen(this,client.options)));btn("Выход",18,y+96,w,20,()->client.scheduleStop());}
  @Override public void render(DrawContext c,int mx,int my,float dt){super.render(c,mx,my,dt);c.getMatrices().push();c.getMatrices().translate(18,20,0);c.getMatrices().scale(2.4f,2.4f,1);text(c,"S T E L L M I N E",0,0,WHITE);c.getMatrices().pop();text(c,"0.1.1 • Fabric 1.20.1",18,height-15,TEAL);}
 }
 static class Library extends Base {
  final boolean server;List<Empire> list;int page=0;
  Library(Screen p,boolean s){super("Государства",p);server=s;list=read();if(list==null)list=new ArrayList<>();}
  @Override protected void init(){int rows=Math.max(1,(height-72)/25);for(int i=page*rows;i<Math.min(list.size(),(page+1)*rows);i++){final int ix=i;Empire e=list.get(i);int y=24+(i-page*rows)*25;btn(e.name+" | "+Empire.RACES[e.race],12,y,width-110,21,()->{if(server){if(ClientPlayNetworking.canSend(Stellmine.SELECT)){var b=PacketByteBufs.create();b.writeString(Stellmine.GSON.toJson(e));ClientPlayNetworking.send(Stellmine.SELECT,b);close();}}else client.setScreen(new Editor(this,e,ix));});if(!server)btn("Удалить",width-92,y,80,21,()->{list.remove(ix);try{write(list);}catch(Exception ex){return;}clearAndInit();});}if(!server)btn("Создать",12,height-42,90,20,()->client.setScreen(new Editor(this,new Empire(),-1)));btn("<",110,height-42,25,20,()->{page=Math.max(0,page-1);clearAndInit();});btn(">",140,height-42,25,20,()->{if((page+1)*rows<list.size())page++;clearAndInit();});btn("Назад",width-92,height-42,80,20,this::close);}
  @Override public void render(DrawContext c,int mx,int my,float dt){super.render(c,mx,my,dt);text(c,server?"Выбор государства на сервере":"Мои государства",12,8,TEAL);}
 }
 static class Editor extends Base {
  final Library lib;final Empire e;final int index;int tab=0,racePage=0,portraitPage=0;String status="";
  Editor(Library p,Empire original,int i){super("Редактор",p);lib=p;e=Stellmine.GSON.fromJson(Stellmine.GSON.toJson(original),Empire.class);index=i;}
  void refresh(){clearAndInit();}
  @Override protected void init(){int left=Math.min(125,width/3), x=left+10, w=width-x-10;btn("Раса и портрет",5,26,left,20,()->{tab=0;refresh();});btn("Правительство",5,49,left,20,()->{tab=1;refresh();});btn("Названия",5,72,left,20,()->{tab=2;refresh();});btn("Назад",5,height-25,left,20,this::close);
   btn("Сохранить",width-100,height-25,95,20,()->{if(!e.valid()){status="Заполни обязательные поля";return;}try{if(index<0)lib.list.add(e);else lib.list.set(index,e);write(lib.list);client.setScreen(lib);}catch(Exception ex){status="Ошибка сохранения";}});
   if(tab==0){int rw=Math.min(115,w/2),rows=Math.max(1,(height-90)/20);for(int i=racePage*rows;i<Math.min(Empire.RACES.length,(racePage+1)*rows);i++){int k=i;btn((e.race==i?"§6":"")+Empire.RACES[i],x,28+(i-racePage*rows)*20,rw,19,()->{e.race=k;e.portrait=-1;portraitPage=0;if(!e.allowed(e.government))e.government=-1;refresh();});}btn("<",x,height-50,25,19,()->{racePage=Math.max(0,racePage-1);refresh();});btn(">",x+29,height-50,25,19,()->{if((racePage+1)*rows<18)racePage++;refresh();});if(e.race>=0){int px=x+rw+5,cols=Math.max(1,(width-px-5)/32),pr=Math.max(1,(height-90)/29),per=cols*pr;for(int i=portraitPage*per;i<Math.min(Empire.PORTRAITS[e.race],(portraitPage+1)*per);i++){int k=i,off=i-portraitPage*per;btn((e.portrait==i?"§6":"")+(i+1),px+(off%cols)*32,28+(off/cols)*29,29,26,()->{e.portrait=k;refresh();});}btn("<",px,height-50,25,19,()->{portraitPage=Math.max(0,portraitPage-1);refresh();});btn(">",px+29,height-50,25,19,()->{if((portraitPage+1)*per<Empire.PORTRAITS[e.race])portraitPage++;refresh();});}}
   if(tab==1){int gw=Math.max(36,w/3);for(int i=0;i<7;i++){int k=i;ButtonWidget b=btn((e.government==i?"§6":"")+Empire.GOV[i],x,25+i*18,gw,17,()->{e.government=k;refresh();});b.active=e.allowed(i);b.setTooltip(Tooltip.of(Text.literal(Empire.EFFECTS[i]+(b.active?"":" | Несовместимо с расой/принципами"))));}int ex=x+gw+4,ew=Math.max(35,width-ex-8);for(int i=0;i<8;i++){int k=i;int yy=25+i*18;btn((e.ethics[i]==1?"§6":e.ethics[i]==2?"§6":"")+Empire.ETHICS[i],ex,yy,Math.max(20,ew-49),17,()->{e.setEthic(k,1);refresh();}).active=!e.gestalt;btn("1",width-51,yy,22,17,()->{e.setEthic(k,1);refresh();}).active=!e.gestalt;btn("2",width-27,yy,22,17,()->{e.setEthic(k,2);refresh();}).active=!e.gestalt;}btn((e.gestalt?"§6":"")+"Гештальт (3)",ex,172,ew,19,()->{e.toggleGestalt();refresh();});btn("Кочевники: "+(e.nomad?"Вкл":"Выкл"),x,153,gw,20,()->{e.nomad=!e.nomad;refresh();});}
   if(tab==2){TextFieldWidget n=new TextFieldWidget(textRenderer,x,45,w,20,Text.literal("Государство"));n.setMaxLength(64);n.setText(e.name);n.setChangedListener(v->e.name=v);addDrawableChild(n);TextFieldWidget s=new TextFieldWidget(textRenderer,x,87,w,20,Text.literal("Раса"));s.setMaxLength(64);s.setText(e.species);s.setChangedListener(v->e.species=v);addDrawableChild(s);}
  }
  @Override public void render(DrawContext c,int mx,int my,float dt){super.render(c,mx,my,dt);text(c,"Редактор • "+(e.name.isBlank()?"Новое государство":e.name),8,8,TEAL);int x=Math.min(125,width/3)+10;if(tab==0){text(c,"Каталог • пронумерованные слоты (без оригинальных портретов)",x,16,GOLD);}if(tab==1){text(c,"Очков: "+(3-e.points())+" / 3",x,height-39,GOLD);}if(tab==2){text(c,"Название государства",x,34,WHITE);text(c,"Название расы",x,76,WHITE);}text(c,status.isEmpty()?(e.valid()?"Готово":"Обязательные разделы не заполнены"):status,8,height-11,e.valid()?TEAL:RED);}
 }
 static class Lobby extends Base {
  final String kind,status;Lobby(String k,String s){super("STELLMINE",null);kind=k;status=s;}
  @Override protected void init(){btn("Выбрать государство",width/2-90,height/2-10,180,20,()->client.setScreen(new Library(this,true)));btn("Закрыть",width/2-90,height/2+15,180,20,this::close);}
  @Override public void render(DrawContext c,int mx,int my,float dt){super.render(c,mx,my,dt);text(c,"STELLMINE • "+kind,10,10,GOLD);text(c,status,10,25,TEAL);text(c,"Экран управления: ранний прототип",10,40,WHITE);}
 }
}
