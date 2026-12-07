package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
final class ProfilePicker extends Screen{
 private final Screen parent;private final List<String> all;private final java.util.function.Consumer<String> select;
 private final List<Button> rows=new ArrayList<>();private List<String> filtered=List.of();private int page;private String filter="";private Button prev,next;
 ProfilePicker(Screen parent,String title,List<String> all,java.util.function.Consumer<String> choose){super(Component.literal(title));this.parent=parent;this.all=List.copyOf(all);select=choose;}
 @Override protected void init(){int w=Math.min(360,width-12),x=(width-w)/2,n=Math.max(1,Math.min(10,(height-80)/23));rows.clear();var q=new EditBox(font,x,25,w,20,Component.literal("Поиск"));q.setMaxLength(96);q.setValue(filter);addRenderableWidget(q);
  for(int i=0;i<n;i++){final int k=i;rows.add(addRenderableWidget(Button.builder(Component.empty(),b->{int ix=page*rows.size()+k;if(ix<filtered.size()){select.accept(filtered.get(ix));onClose();}}).bounds(x,49+i*23,w,20).build()));}
  prev=addRenderableWidget(Button.builder(Component.literal("‹"),b->{page--;refresh();}).bounds(x,height-24,36,20).build());next=addRenderableWidget(Button.builder(Component.literal("›"),b->{page++;refresh();}).bounds(x+40,height-24,36,20).build());addRenderableWidget(Button.builder(Component.literal("Назад"),b->onClose()).bounds(x+w-70,height-24,70,20).build());q.setResponder(s->{filter=s;page=0;refresh();});refresh();setInitialFocus(q);}
 private void refresh(){filtered=all.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))).toList();int cap=rows.size();page=Math.max(0,Math.min(page,Math.max(0,(filtered.size()-1)/cap)));for(int i=0;i<cap;i++){var b=rows.get(i);int k=page*cap+i;b.visible=k<filtered.size();b.active=b.visible;if(b.visible)b.setMessage(Component.literal(filtered.get(k)));}prev.active=page>0;next.active=(page+1)*cap<filtered.size();}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xf0121721);g.drawCenteredString(font,title,width/2,8,0xffffff);g.drawCenteredString(font,(page+1)+" / "+Math.max(1,(filtered.size()+rows.size()-1)/rows.size()),width/2,height-18,0xcbd6e8);super.render(g,mx,my,dt);}
 @Override public boolean isPauseScreen(){return false;}@Override public void onClose(){minecraft.setScreen(parent);}
}
