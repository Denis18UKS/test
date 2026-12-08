package dev.traskin.technology;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import java.lang.reflect.Method;
import java.util.UUID;
/** Optional adapters for CAR 1.21.1-v1-neoforge and Create 6.x. */
final class OptionalCompat{
 private static Method server,client,hidden,speed,shaft;private static Class<?> kinetic,rotate;
 private static boolean cosmeticOk,createOk;
 private static String cosmeticStatus="не установлен",createStatus="не установлен";
 static synchronized boolean cosmeticAvailable(){
  if(cosmeticOk)return true;
  if(!ModList.get().isLoaded("cosmeticarmorreworked"))return false;
  try{
   Class<?> api=Class.forName("lain.mods.cos.api.CosArmorAPI");Class<?> slots=Class.forName("lain.mods.cos.api.inventory.CAStacksBase");
   server=api.getMethod("getCAStacks",UUID.class);client=api.getMethod("getCAStacksClient",UUID.class);hidden=slots.getMethod("isSkinArmor",int.class);
   cosmeticOk=IItemHandlerModifiable.class.isAssignableFrom(slots);cosmeticStatus=cosmeticOk?"API OK":"неподдерживаемый инвентарь";
  }catch(ReflectiveOperationException|LinkageError|RuntimeException e){cosmeticStatus=e.getClass().getSimpleName()+": "+e.getMessage();}
  return cosmeticOk;
 }
 static CosmeticSlots cosmetics(Player p,boolean remote){
  if(!cosmeticAvailable())return null;
  try{
   Object handler=(remote?client:server).invoke(null,p.getUUID());if(!(handler instanceof IItemHandlerModifiable inv)||inv.getSlots()<4)return null;
   return new CosmeticSlots(){
    public Object identity(){return handler;}
    public ItemStack get(int i){return inv.getStackInSlot(3-i);}
    public void set(int i,ItemStack s){inv.setStackInSlot(3-i,s);}
    public boolean hidden(int i){try{return Boolean.TRUE.equals(hidden.invoke(handler,3-i));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
   };
  }catch(ReflectiveOperationException|RuntimeException e){cosmeticStatus="Ошибка инвентаря: "+e;return null;}
 }
 static synchronized boolean createAvailable(){
  if(createOk)return true;if(!ModList.get().isLoaded("create"))return false;
  try{kinetic=Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity");rotate=Class.forName("com.simibubi.create.content.kinetics.base.IRotate");speed=kinetic.getMethod("getSpeed");shaft=rotate.getMethod("hasShaftTowards",LevelReader.class,BlockPos.class,BlockState.class,Direction.class);createOk=true;createStatus="API OK";}
  catch(ReflectiveOperationException|LinkageError|RuntimeException e){createStatus=e.getClass().getSimpleName()+": "+e.getMessage();}
  return createOk;
 }
 static String status(){cosmeticAvailable();createAvailable();return "CAR: "+cosmeticStatus+" | Create: "+createStatus;}
 static float rpm(Station s){
  if(!createAvailable()||s.getLevel()==null)return 0;float best=0;
  for(Direction d:Direction.values()){
   var pos=s.getBlockPos().relative(d);if(!s.getLevel().hasChunkAt(pos))continue;var state=s.getLevel().getBlockState(pos);var be=s.getLevel().getBlockEntity(pos);
   if(!kinetic.isInstance(be)||!rotate.isInstance(state.getBlock()))continue;
   try{if(!Boolean.TRUE.equals(shaft.invoke(state.getBlock(),s.getLevel(),pos,state,d.getOpposite())))continue;float v=Math.abs(((Number)speed.invoke(be)).floatValue());if(Float.isFinite(v))best=Math.max(best,v);}
   catch(ReflectiveOperationException|RuntimeException ex){createStatus="Ошибка RPM: "+ex;}
  }return best;
 }
}
