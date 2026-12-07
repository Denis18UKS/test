package dev.traskin.technology;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
final class ReportMenu extends AbstractContainerMenu{
 private final ContainerData data;
 ReportMenu(int id,Inventory inv){this(id,inv,new int[6]);}
 ReportMenu(int id,Inventory inv,int[] snapshot){super(TechPlatform.reportType(),id);data=new SimpleContainerData(6);for(int i=0;i<6;i++)data.set(i,snapshot[i]);addDataSlots(data);}
 int value(int i){return data.get(i);}
 @Override public boolean stillValid(Player p){return true;}
 @Override public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
}
