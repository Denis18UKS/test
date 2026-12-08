package dev.traskin.technology;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
final class SettingsMenu extends AbstractContainerMenu{
 private final ContainerData data;private final Station station;
 SettingsMenu(int id,Inventory inv){this(id,inv,null);}
 SettingsMenu(int id,Inventory inv,Station s){super(TechPlatform.settingsType(),id);station=s;data=s==null?new SimpleContainerData(10):new ContainerData(){
 public int get(int i){return switch(i){case 0->s.equip()?1:0;case 1->s.cosmeticMode?1:0;case 2->s.kineticPower?1:0;case 3->s.autoReverse?1:0;case 4->s.redstone?1:0;case 5->TechPlatform.cosmeticAvailable()?1:0;case 6->TechPlatform.createAvailable()?1:0;case 7->s.reverse?1:0;case 8->Math.min(32767,Math.round(TechPlatform.rpm(s)*10));case 9->s.returnMask!=0?1:0;default->0;};}
 public void set(int i,int v){}public int getCount(){return 10;}};addDataSlots(data);if(s!=null)s.startOpen(inv.player);}
 int value(int i){return data.get(i);}
 @Override public boolean stillValid(Player p){return station==null||station.stillValid(p);}
 @Override public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||station.active)return false;var s=station;switch(id){
 case 0:if(!s.equip()||(!s.cosmeticMode&&!TechPlatform.cosmeticAvailable())||s.returnMask!=0)return false;s.cosmeticMode=!s.cosmeticMode;break;
 case 1:if(!s.kineticPower&&!TechPlatform.createAvailable())return false;s.kineticPower=!s.kineticPower;break;
 case 2:if(!s.equip())return false;s.autoReverse=!s.autoReverse;break;
 case 3:s.redstone=!s.redstone;break;
 case 4:if(!s.equip()||s.autoReverse||s.cosmeticMode)return false;s.reverse=!s.reverse;break;
 default:return false;
 }s.sync();broadcastChanges();return true;}
 @Override public void removed(Player p){super.removed(p);if(station!=null)station.stopOpen(p);}
}
