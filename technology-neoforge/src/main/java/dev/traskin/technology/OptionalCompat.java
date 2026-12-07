package dev.traskin.technology;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;
import java.lang.reflect.Method;
import java.util.UUID;
/** No direct references to optional mod classes; absence is safe. */
final class OptionalCompat{
 private static Method server,client,get,set,hidden,speed;private static Class<?> kinetic;
 private static boolean cosmeticChecked,createChecked,cosmeticOk,createOk;
 static boolean cosmeticAvailable(){
  if(!cosmeticChecked){cosmeticChecked=true;if(ModList.get().isLoaded("cosmeticarmorreworked"))try{
   Class<?> api=Class.forName("lain.mods.cos.api.CosArmorAPI");Class<?> slots=Class.forName("lain.mods.cos.api.inventory.CAStacksBase");
   server=api.getMethod("getCAStacks",UUID.class);client=api.getMethod("getCAStacksClient",UUID.class);
   get=slots.getMethod("getStackInSlot",int.class);set=slots.getMethod("setStackInSlot",int.class,ItemStack.class);hidden=slots.getMethod("isSkinArmor",int.class);cosmeticOk=true;
  }catch(ReflectiveOperationException|LinkageError e){System.err.println("[TRASkin Technology] Cosmetic API unavailable: "+e);}}
  return cosmeticOk;
 }
 static CosmeticSlots cosmetics(Player p,boolean remote){
  if(!cosmeticAvailable())return null;try{Object handler=(remote?client:server).invoke(null,p.getUUID());if(handler==null)return null;return new CosmeticSlots(){
   public Object identity(){return handler;}
   public ItemStack get(int i){try{return (ItemStack)get.invoke(handler,3-i);}catch(ReflectiveOperationException e){return null;}}
   public void set(int i,ItemStack s){try{set.invoke(handler,3-i,s);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
   public boolean hidden(int i){try{return (Boolean)hidden.invoke(handler,3-i);}catch(ReflectiveOperationException e){return false;}}
  };}catch(ReflectiveOperationException|RuntimeException e){return null;}
 }
 static boolean createAvailable(){
  if(!createChecked){createChecked=true;if(ModList.get().isLoaded("create"))try{kinetic=Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity");speed=kinetic.getMethod("getSpeed");createOk=true;}catch(ReflectiveOperationException|LinkageError e){System.err.println("[TRASkin Technology] Create API unavailable: "+e);}}
  return createOk;
 }
 static float rpm(Station s){
  if(!createAvailable()||s.getLevel()==null)return 0;float best=0;
  for(Direction d:Direction.values()){
   var pos=s.getBlockPos().relative(d);if(!s.getLevel().hasChunkAt(pos))continue;var state=s.getLevel().getBlockState(pos);
   var key=BuiltInRegistries.BLOCK.getKey(state.getBlock());if(!key.getNamespace().equals("create")||!key.getPath().equals("shaft")||!state.hasProperty(BlockStateProperties.AXIS)||state.getValue(BlockStateProperties.AXIS)!=d.getAxis())continue;
   var be=s.getLevel().getBlockEntity(pos);if(!kinetic.isInstance(be))continue;
   try{float v=Math.abs(((Number)speed.invoke(be)).floatValue());if(Float.isFinite(v))best=Math.max(best,v);}catch(ReflectiveOperationException|RuntimeException ex){return 0;}
  }return best;
 }
}
