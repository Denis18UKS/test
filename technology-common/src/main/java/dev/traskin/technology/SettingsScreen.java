package dev.traskin.technology;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
final class SettingsScreen extends AbstractContainerScreen<SettingsMenu>{
 private final Button[] buttons=new Button[5];
 SettingsScreen(SettingsMenu m,Inventory i,Component t){super(m,i,t);imageWidth=240;imageHeight=188;}
 @Override protected void init(){super.init();for(int i=0;i<5;i++){final int id=i;buttons[i]=addRenderableWidget(Button.builder(Component.empty(),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}).bounds(leftPos+12,topPos+29+i*24,216,20).build());}refresh();}
 private void refresh(){if(buttons[0]==null)return;buttons[0].setMessage(Component.literal(menu.value(1)==1?"Режим: косметические слоты":"Режим: хранилище"));buttons[0].active=menu.value(0)==1&&menu.value(9)==0&&(menu.value(5)==1||menu.value(1)==1);
 buttons[1].setMessage(Component.literal("Питание Create: "+(menu.value(2)==1?"вкл.":menu.value(6)==0?"недоступно":"выкл.")));buttons[1].active=menu.value(6)==1||menu.value(2)==1;
 buttons[2].setMessage(Component.literal("Автовозврат: "+(menu.value(3)==1?"вкл.":"выкл.")));buttons[2].active=menu.value(0)==1&&menu.value(1)==0;
 buttons[3].setMessage(Component.literal("Запуск: "+(menu.value(4)==1?"редстоун":"при наступлении")));
 buttons[4].setMessage(Component.literal("Ручной режим: "+(menu.value(7)==1?"снять":"надеть")));buttons[4].active=menu.value(0)==1&&menu.value(3)==0&&menu.value(1)==0;}
 @Override protected void renderBg(GuiGraphics g,float delta,int x,int y){g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff152432);g.fill(leftPos+1,topPos+1,leftPos+imageWidth-1,topPos+3,0xff35c9f3);refresh();}
 @Override protected void renderLabels(GuiGraphics g,int x,int y){g.drawCenteredString(font,title,imageWidth/2,11,0xffa4efff);g.drawCenteredString(font,"Create: "+(menu.value(6)==1?String.format(java.util.Locale.ROOT,"%.1f RPM",menu.value(8)/10f):"не обнаружен"),imageWidth/2,153,0xffa7bccb);g.drawCenteredString(font,"Shift+ПКМ — настройки",imageWidth/2,166,0xffa7bccb);}
}
