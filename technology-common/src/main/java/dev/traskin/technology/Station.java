package dev.traskin.technology;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.*;
abstract class Station extends BlockEntity implements WorldlyContainer,MenuProvider {
 static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
 final NonNullList<ItemStack> items=NonNullList.withSize(9,ItemStack.EMPTY);
 final NonNullList<ItemStack> renderGear=NonNullList.withSize(8,ItemStack.EMPTY);
 int scanMask;
 int duration=100,primary=0x38d8ff,secondary=0xffc15c,intensity=220,returnMask,returnPresent;
 boolean redstone,reverse,active,lastPower,armed=true;
 long start;UUID subject,returnOwner;int viewers;
 Station(BlockPos p,BlockState s){super(TechPlatform.entityType(),p,s);}
 boolean equip(){return getBlockState().is(TechPlatform.equipment());}
 void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
 void sound(SoundEvent event,float pitch){level.playSound(null,worldPosition,event,SoundSource.BLOCKS,.65f,pitch);}
 void message(ServerPlayer p,String s){p.displayClientMessage(Component.literal(s),true);}
 private boolean standing(ServerPlayer p){double x=p.getX()-worldPosition.getX(),z=p.getZ()-worldPosition.getZ(),y=p.getY()-worldPosition.getY();return p.isAlive()&&!p.isSpectator()&&p.onGround()&&x>=.10&&x<=.90&&z>=.10&&z<=.90&&y>=.23&&y<=.38;}
 static void tick(Level l,BlockPos pos,BlockState s,Station e){if(!l.isClientSide)e.tickServer();}
 void tickServer(){
  var people=level.getEntitiesOfClass(ServerPlayer.class,new AABB(worldPosition.getX(),worldPosition.getY()+.20,worldPosition.getZ(),worldPosition.getX()+1,worldPosition.getY()+2.3,worldPosition.getZ()+1),this::standing);
  boolean power=level.hasNeighborSignal(worldPosition),rising=power&&!lastPower;lastPower=power;
  if(active){ServerPlayer p=people.stream().filter(a->a.getUUID().equals(subject)).findFirst().orElse(null);
   if(p==null||people.size()!=1||p.containerMenu!=p.inventoryMenu){if(p!=null)message(p,"Сканирование прервано");finish(false);return;}
   long elapsed=level.getGameTime()-start;
   if(elapsed>=duration){if(equip()){String result=exchange(p);message(p,result);finish(result.startsWith("Готово"));}else{finish(true);report(p);}return;}
   if(elapsed%10==0)message(p,(equip()?"Экипировка: ":"Сканирование: ")+Math.min(99,elapsed*100/duration)+"%");return;
  }
  if(people.isEmpty()){armed=true;return;}
  if(people.size()!=1||!armed||viewers>0||redstone&&!rising)return;
  ServerPlayer p=people.get(0);if(p.containerMenu!=p.inventoryMenu)return;
  if(equip()&&returnOwner!=null&&!p.getUUID().equals(returnOwner)){armed=false;message(p,"Станция хранит комплект другого игрока");return;}
  if(equip()){String err=prepare(p);if(err!=null){armed=false;message(p,err);return;}}
  armed=false;subject=p.getUUID();start=level.getGameTime();active=true;sync();sound(SoundEvents.BEACON_ACTIVATE,1.35f);message(p,equip()?"Станция экипировки запущена":"Цифровое сканирование запущено");
 }
 private void finish(boolean ok){active=false;subject=null;start=0;scanMask=0;renderGear.clear();sync();sound(SoundEvents.BEACON_DEACTIVATE,ok?1.35f:.65f);}
 private String prepare(ServerPlayer p){
  int mask=reverse?returnMask:0,src=reverse?4:0,dst=reverse?0:4;
  if(reverse&&!p.getUUID().equals(returnOwner))return "Отмена: нет вашего комплекта";
  if(!reverse){if(returnMask!=0)return "Отмена: восстановите комплект или завершите обмен";for(int i=0;i<4;i++)if(!items.get(i).isEmpty())mask|=1<<i;}
  if(mask==0)return "Отмена: нет снаряжения";
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0){ItemStack incoming=items.get(src+i),old=p.getItemBySlot(SLOTS[i]);
   if(!items.get(dst+i).isEmpty())return "Отмена: освободите выходные слоты";
   if(reverse&&((returnPresent&(1<<i))!=0)==incoming.isEmpty())return "Отмена: возвращаемый комплект неполный";
   if(!incoming.isEmpty()&&(incoming.getCount()!=1||!TechPlatform.fits(p,incoming,SLOTS[i])))return "Отмена: неверный предмет в слоте "+(src+i+1);
   if(!old.isEmpty()&&(old.getCount()!=1||TechPlatform.bound(old)))return "Отмена: надетый предмет нельзя снять";
  }
  scanMask=mask;renderGear.clear();
  for(int i=0;i<4;i++){ItemStack old=p.getItemBySlot(SLOTS[i]);renderGear.set(i,old.copy());renderGear.set(i+4,((mask&(1<<i))!=0?items.get(src+i):old).copy());}
  return null;
 }
 private String exchange(ServerPlayer p){
  int mask=scanMask,src=reverse?4:0,dst=reverse?0:4;
  if(mask==0)return "Отмена: нет подготовленного комплекта";
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0){
   if(!ItemStack.matches(p.getItemBySlot(SLOTS[i]),renderGear.get(i))||!ItemStack.matches(items.get(src+i),renderGear.get(i+4))||!items.get(dst+i).isEmpty())return "Отмена: экипировка изменилась во время сканирования";
  }
  int present=0;
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0){ItemStack old=p.getItemBySlot(SLOTS[i]),incoming=items.get(src+i);if(!old.isEmpty())present|=1<<i;items.set(src+i,ItemStack.EMPTY);p.setItemSlot(SLOTS[i],incoming);items.set(dst+i,old);}
  if(reverse){returnMask=0;returnPresent=0;returnOwner=null;reverse=false;}else{returnMask=mask;returnPresent=present;returnOwner=p.getUUID();}
  p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();sync();return "Готово: "+(src==4?"прежнее снаряжение восстановлено":"защитное снаряжение надето");
 }
 void report(ServerPlayer p){
  int[] data={(int)Math.ceil(p.getHealth()*10),(int)Math.ceil(p.getMaxHealth()*10),p.getFoodData().getFoodLevel(),p.getArmorValue(),p.getActiveEffects().size(),0};
  for(int i=0;i<4;i++)if(!p.getItemBySlot(SLOTS[i]).isEmpty())data[5]|=1<<i;
  p.openMenu(new SimpleMenuProvider((id,inv,pl)->new ReportMenu(id,inv,data),Component.literal("Результаты сканирования")));
  String[] labels={"Шлем","Нагрудник","Поножи","Ботинки"};
  for(int i=0;i<4;i++){ItemStack st=p.getItemBySlot(SLOTS[i]);p.sendSystemMessage(Component.literal(labels[i]+": ").append(st.isEmpty()?Component.literal("нет"):st.getHoverName()));}
  for(var effect:p.getActiveEffects())p.sendSystemMessage(Component.literal("Эффект: ").append(Component.translatable(effect.getDescriptionId())).append(" "+(effect.getAmplifier()+1)));
 }
 void interact(ServerPlayer p,boolean sneak){
  if(active){message(p,"Станция занята");return;}
  if(equip()&&returnOwner!=null&&!p.getUUID().equals(returnOwner)){message(p,"Станция хранит комплект другого игрока");return;}
  if(sneak){if(equip()){reverse=!reverse;message(p,reverse?"Режим: восстановление":"Режим: экипировка");}else{redstone=!redstone;message(p,redstone?"Запуск: редстоун":"Запуск: при наступлении");}sync();return;}
  if(equip()){p.openMenu(this);p.sendSystemMessage(Component.literal("1–4: шлем, нагрудник, поножи, ботинки. 5–8: снятые предметы. Shift+ПКМ: восстановление. /tratech release <pos>: завершить обмен после извлечения старого комплекта."));}
  else message(p,"Встаньте на платформу. Shift+ПКМ: переключить режим запуска.");
 }
 void writeMeta(CompoundTag t){t.putInt("Duration",duration);t.putInt("Primary",primary);t.putInt("Secondary",secondary);t.putInt("Intensity",intensity);t.putBoolean("Redstone",redstone);t.putBoolean("Reverse",reverse);}
 void readMeta(CompoundTag t){if(t.contains("Duration"))duration=Math.max(20,Math.min(600,t.getInt("Duration")));if(t.contains("Primary"))primary=t.getInt("Primary")&0xffffff;if(t.contains("Secondary"))secondary=t.getInt("Secondary")&0xffffff;if(t.contains("Intensity"))intensity=Math.max(0,Math.min(255,t.getInt("Intensity")));redstone=t.getBoolean("Redstone");reverse=t.getBoolean("Reverse");}
 void writePersistent(CompoundTag t){writeMeta(t);t.putInt("ReturnMask",returnMask);t.putInt("ReturnPresent",returnPresent);if(returnOwner!=null)t.putUUID("ReturnOwner",returnOwner);}
 void readPersistent(CompoundTag t){readMeta(t);returnMask=t.getInt("ReturnMask")&15;returnPresent=t.getInt("ReturnPresent")&15;returnOwner=t.hasUUID("ReturnOwner")?t.getUUID("ReturnOwner"):null;if(returnOwner==null)returnMask=0;active=false;subject=null;scanMask=0;renderGear.clear();armed=true;}
 CompoundTag visual(){CompoundTag t=new CompoundTag();t.putBoolean("VisualOnly",true);writeMeta(t);t.putBoolean("Active",active);t.putLong("Start",start);t.putInt("ScanMask",scanMask);if(subject!=null)t.putUUID("Subject",subject);return t;}
 void readVisual(CompoundTag t){readMeta(t);active=t.getBoolean("Active");start=t.getLong("Start");scanMask=t.getInt("ScanMask")&15;subject=t.hasUUID("Subject")?t.getUUID("Subject"):null;}
 @Override public int getContainerSize(){return 9;}
 @Override public boolean isEmpty(){return items.stream().allMatch(ItemStack::isEmpty);}
 @Override public ItemStack getItem(int i){return items.get(i);}
 @Override public ItemStack removeItem(int i,int n){if(active)return ItemStack.EMPTY;ItemStack result=ContainerHelper.removeItem(items,i,n);if(!result.isEmpty())setChanged();return result;}
 @Override public ItemStack removeItemNoUpdate(int i){return active?ItemStack.EMPTY:ContainerHelper.takeItem(items,i);}
 @Override public void setItem(int i,ItemStack st){if(active)return;items.set(i,st);if(st.getCount()>getMaxStackSize())st.setCount(getMaxStackSize());setChanged();}
 @Override public boolean canPlaceItem(int i,ItemStack st){return !active;}
 @Override public int[] getSlotsForFace(Direction side){return new int[0];}
 @Override public boolean canPlaceItemThroughFace(int i,ItemStack st,Direction d){return false;}
 @Override public boolean canTakeItemThroughFace(int i,ItemStack st,Direction d){return false;}
 @Override public void startOpen(Player p){if(!p.isSpectator())viewers++;}
 @Override public void stopOpen(Player p){if(!p.isSpectator())viewers=Math.max(0,viewers-1);}
 @Override public boolean stillValid(Player p){return !active&&level!=null&&level.getBlockEntity(worldPosition)==this&&p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64&&(returnOwner==null||p.getUUID().equals(returnOwner));}
 @Override public void clearContent(){if(!active)items.clear();setChanged();}
 @Override public Component getDisplayName(){return Component.literal("Экипировка: 1–4 вход / 5–8 выход");}
 @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return new ChestMenu(MenuType.GENERIC_9x1,id,inv,this,1);}
}
