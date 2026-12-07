package dev.traskin.technology;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
final class ReportScreen extends AbstractContainerScreen<ReportMenu>{
 ReportScreen(ReportMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=216;imageHeight=164;}
 @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){
  int x=leftPos,y=topPos;g.fill(x,y,x+imageWidth,y+imageHeight,0xff101d29);g.fill(x+1,y+1,x+imageWidth-1,y+3,0xff4ddcff);
  g.fill(x+10,y+34,x+206,y+50,0xff263c4d);int hp=Math.min(196,Math.max(0,(int)(196f*menu.value(0)/Math.max(1,menu.value(1)))));g.fill(x+10,y+34,x+10+hp,y+50,0xff276d70);
  g.drawString(font,"Здоровье: "+menu.value(0)/10f+" / "+menu.value(1)/10f,x+15,y+38,0xffffff);
  g.drawString(font,"Сытость: "+menu.value(2)+"/20",x+12,y+59,0xffc7e9ff);g.drawString(font,"Броня: "+menu.value(3),x+12,y+73,0xffc7e9ff);g.drawString(font,"Активные эффекты: "+menu.value(4),x+12,y+87,0xffc7e9ff);
  String[] names={"Шлем","Нагрудник","Поножи","Ботинки"};for(int i=0;i<4;i++)g.drawString(font,names[i]+": "+(((menu.value(5)&1<<i)!=0)?"есть":"нет"),x+12+(i%2)*104,y+107+(i/2)*15,0xff8ee8ea);
  g.drawCenteredString(font,"Подробности — в чате",x+108,y+146,0xff92a7b5);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawCenteredString(font,title,imageWidth/2,13,0xff9beeff);}
}
