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
 final NonNullList<ItemStack> actualGear=NonNullList.withSize(8,ItemStack.EMPTY);
 int scanMask;
 boolean cosmeticMode,kineticPower,autoReverse=true;
 float work,rate=1;
 long workTick;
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
   float nextRate=powerRate();
   if(nextRate!=rate){rate=nextRate;workTick=level.getGameTime();sync();}
   if(rate<=0){if(level.getGameTime()%20==0)message(p,"Ожидание вращения Create");return;}
   work=Math.min(duration,work+rate);workTick=level.getGameTime();
   if(kineticPower&&level.getGameTime()%5==0)sync();
   long elapsed=(long)work;
   if(elapsed>=duration){if(equip()){String result=exchange(p);message(p,result);finish(result.startsWith("Готово"));}else{finish(true);report(p);}return;}
   if(elapsed%10==0)message(p,(equip()?"Экипировка: ":"Сканирование: ")+Math.min(99,elapsed*100/duration)+"%");return;
  }
  if(people.isEmpty()){armed=true;return;}
  if(people.size()!=1||!armed||viewers>0||redstone&&!rising)return;
  ServerPlayer p=people.get(0);if(p.containerMenu!=p.inventoryMenu)return;
  if(equip()&&returnOwner!=null&&!p.getUUID().equals(returnOwner)){armed=false;message(p,"Станция хранит комплект другого игрока");return;}
  if(powerRate()<=0){if(level.getGameTime()%20==0)message(p,"Нет вращения Create");return;}
  if(equip()){if(!cosmeticMode&&autoReverse)reverse=returnMask!=0&&p.getUUID().equals(returnOwner);String err=prepare(p);if(err!=null){armed=false;message(p,err);return;}}
  armed=false;subject=p.getUUID();start=level.getGameTime();work=0;workTick=start;rate=powerRate();active=true;sync();sound(SoundEvents.BEACON_ACTIVATE,1.35f);message(p,equip()?"Станция экипировки запущена":"Цифровое сканирование запущено");
 }
 private void finish(boolean ok){active=false;subject=null;start=0;scanMask=0;renderGear.clear();actualGear.clear();work=0;sync();sound(SoundEvents.BEACON_DEACTIVATE,ok?1.35f:.65f);}
 float powerRate(){if(!kineticPower)return 1;float rpm=TechPlatform.rpm(this);return rpm<=0?0:Math.min(4,Math.max(.125f,rpm/32f));}
 private String prepare(ServerPlayer p){
  if(cosmeticMode)return prepareCosmetic(p);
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
  scanMask=mask;renderGear.clear();actualGear.clear();
  for(int i=0;i<4;i++){ItemStack old=p.getItemBySlot(SLOTS[i]);ItemStack next=(mask&(1<<i))!=0?items.get(src+i):old;actualGear.set(i,old.copy());actualGear.set(i+4,next.copy());renderGear.set(i,TechPlatform.visible(p,i,old).copy());renderGear.set(i+4,TechPlatform.visible(p,i,next).copy());}
  return null;
 }
 private String exchange(ServerPlayer p){
  if(cosmeticMode)return exchangeCosmetic(p);
  int mask=scanMask,src=reverse?4:0,dst=reverse?0:4;
  if(mask==0)return "Отмена: нет подготовленного комплекта";
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0){
   if(!ItemStack.matches(p.getItemBySlot(SLOTS[i]),actualGear.get(i))||!ItemStack.matches(items.get(src+i),actualGear.get(i+4))||!items.get(dst+i).isEmpty())return "Отмена: экипировка изменилась во время сканирования";
  }
  int present=0;
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0){ItemStack old=p.getItemBySlot(SLOTS[i]),incoming=items.get(src+i);if(!old.isEmpty())present|=1<<i;items.set(src+i,ItemStack.EMPTY);p.setItemSlot(SLOTS[i],incoming);items.set(dst+i,old);}
  if(reverse){returnMask=0;returnPresent=0;returnOwner=null;reverse=false;}else{returnMask=mask;returnPresent=present;returnOwner=p.getUUID();}
  p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();sync();return "Готово: "+(src==4?"прежнее снаряжение восстановлено":"защитное снаряжение надето");
 }
 private String prepareCosmetic(ServerPlayer p){
  if(returnMask!=0)return "Отмена: сначала верните комплект станции";
  var c=TechPlatform.cosmetics(p,false);if(c==null)return "Cosmetic Armor Reworked недоступен";
  scanMask=0;actualGear.clear();renderGear.clear();
  for(int i=0;i<4;i++){ItemStack real=p.getItemBySlot(SLOTS[i]),cos=c.get(i);if(cos==null)return "Ошибка чтения косметических слотов";
   if(!real.isEmpty()&&(real.getCount()!=1||TechPlatform.bound(real))||!cos.isEmpty()&&(cos.getCount()!=1||TechPlatform.bound(cos)||!TechPlatform.fits(p,cos,SLOTS[i])))return "Отмена: несовместимый или несъёмный предмет";
   actualGear.set(i,real.copy());actualGear.set(i+4,cos.copy());if(!ItemStack.matches(real,cos))scanMask|=1<<i;
   renderGear.set(i,c.hidden(i)?ItemStack.EMPTY:(cos.isEmpty()?real:cos).copy());
   renderGear.set(i+4,c.hidden(i)?ItemStack.EMPTY:(real.isEmpty()?cos:real).copy());
  }
  return scanMask==0?"Комплекты совпадают":null;
 }
 private String exchangeCosmetic(ServerPlayer p){
  var c=TechPlatform.cosmetics(p,false);if(c==null)return "Отмена: косметические слоты недоступны";
  for(int i=0;i<4;i++){ItemStack now=c.get(i);if(now==null||!ItemStack.matches(now,actualGear.get(i+4))||!ItemStack.matches(p.getItemBySlot(SLOTS[i]),actualGear.get(i)))return "Отмена: экипировка изменилась";}
  int changed=0;
  try{for(int i=0;i<4;i++){if((scanMask&(1<<i))==0)continue;changed|=1<<i;c.set(i,actualGear.get(i).copy());p.setItemSlot(SLOTS[i],actualGear.get(i+4).copy());}}
  catch(RuntimeException ex){for(int i=0;i<4;i++)if((changed&(1<<i))!=0){try{c.set(i,actualGear.get(i+4).copy());p.setItemSlot(SLOTS[i],actualGear.get(i).copy());}catch(RuntimeException rollback){System.err.println("[TRASkin Technology] rollback failed: "+rollback);}}return "Ошибка обмена косметических слотов";}
  p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();return "Готово: основная и косметическая броня поменялись местами";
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
  if(sneak||!equip()){p.openMenu(new SimpleMenuProvider((id,inv,pl)->new SettingsMenu(id,inv,this),Component.literal("Настройки станции")));return;}
  if(cosmeticMode){p.openMenu(new SimpleMenuProvider((id,inv,pl)->new SettingsMenu(id,inv,this),Component.literal("Настройки станции")));return;}
  p.openMenu(this);p.sendSystemMessage(Component.literal("1–4: защитное снаряжение. 5–8: снятые предметы. Сойдите и встаньте снова для возврата. Shift+ПКМ: настройки."));
 }
 void writeMeta(CompoundTag t){t.putInt("Duration",duration);t.putInt("Primary",primary);t.putInt("Secondary",secondary);t.putInt("Intensity",intensity);t.putBoolean("Redstone",redstone);t.putBoolean("Reverse",reverse);t.putBoolean("CosmeticMode",cosmeticMode);t.putBoolean("KineticPower",kineticPower);t.putBoolean("AutoReverse",autoReverse);}
 void readMeta(CompoundTag t){if(t.contains("Duration"))duration=Math.max(20,Math.min(600,t.getInt("Duration")));if(t.contains("Primary"))primary=t.getInt("Primary")&0xffffff;if(t.contains("Secondary"))secondary=t.getInt("Secondary")&0xffffff;if(t.contains("Intensity"))intensity=Math.max(0,Math.min(255,t.getInt("Intensity")));redstone=t.getBoolean("Redstone");reverse=t.getBoolean("Reverse");cosmeticMode=t.getBoolean("CosmeticMode")&&TechPlatform.cosmeticAvailable();kineticPower=t.getBoolean("KineticPower")&&TechPlatform.createAvailable();autoReverse=!t.contains("AutoReverse")||t.getBoolean("AutoReverse");}
 void writePersistent(CompoundTag t){writeMeta(t);t.putInt("ReturnMask",returnMask);t.putInt("ReturnPresent",returnPresent);if(returnOwner!=null)t.putUUID("ReturnOwner",returnOwner);}
 void readPersistent(CompoundTag t){readMeta(t);returnMask=t.getInt("ReturnMask")&15;returnPresent=t.getInt("ReturnPresent")&15;returnOwner=t.hasUUID("ReturnOwner")?t.getUUID("ReturnOwner"):null;if(returnOwner==null)returnMask=0;active=false;subject=null;scanMask=0;renderGear.clear();actualGear.clear();armed=true;}
 CompoundTag visual(){CompoundTag t=new CompoundTag();t.putBoolean("VisualOnly",true);writeMeta(t);t.putBoolean("Active",active);t.putLong("Start",start);t.putInt("ScanMask",scanMask);t.putFloat("Work",work);t.putFloat("Rate",rate);t.putLong("WorkTick",workTick);if(subject!=null)t.putUUID("Subject",subject);return t;}
 void readVisual(CompoundTag t){readMeta(t);active=t.getBoolean("Active");start=t.getLong("Start");scanMask=t.getInt("ScanMask")&15;work=t.getFloat("Work");rate=t.getFloat("Rate");workTick=t.getLong("WorkTick");subject=t.hasUUID("Subject")?t.getUUID("Subject"):null;}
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
