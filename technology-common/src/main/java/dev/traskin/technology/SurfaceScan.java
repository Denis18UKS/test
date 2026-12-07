package dev.traskin.technology;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import java.util.*;
/** Client-only, render-scoped surface projection. Never changes the player inventory or skin. */
public final class SurfaceScan {
 static ShaderInstance shader;
 private static final ThreadLocal<Frame> FRAME=new ThreadLocal<>();
 private static final ThreadLocal<ArmorView> ARMOR=new ThreadLocal<>();
 private record ArmorView(Player player,Station station,int side,Object cosmeticHandler){}
 private static final VertexConsumer DISCARD=(VertexConsumer)java.lang.reflect.Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),new Class<?>[]{VertexConsumer.class},(proxy,method,args)->method.getReturnType()==VertexConsumer.class?proxy:null);
 private static final class Frame {
  final AbstractClientPlayer player;final Station station;final MultiBufferSource.BufferSource source;
  final float[] plane;final float progress;final boolean hand;
  final Map<RenderType,RenderType> body=new IdentityHashMap<>();
  final Map<RenderType,RenderType> old=new IdentityHashMap<>(),next=new IdentityHashMap<>();
  Frame(AbstractClientPlayer p,Station s,MultiBufferSource.BufferSource src,PoseStack pose,float t,boolean hand){
   player=p;station=s;source=src;progress=t;this.hand=hand;
   Matrix4f i=new Matrix4f(pose.last().pose()).invert();
   float scale=hand?-.5f:1f/Math.max(.5f,p.getBbHeight());
   plane=new float[]{i.m01()*scale,i.m11()*scale,i.m21()*scale,i.m31()*scale+(hand?.75f:0f)};
  }
 }
 private static Station find(AbstractClientPlayer p){
  if(p.isInvisible()||p.isSpectator()||p.level()!=Minecraft.getInstance().level)return null;
  BlockPos pos=BlockPos.containing(p.getX(),p.getY()-.10,p.getZ());
  if(p.level().getBlockEntity(pos) instanceof Station s&&s.active&&p.getUUID().equals(s.subject))return s;return null;
 }
 public static void begin(AbstractClientPlayer p,PoseStack pose,MultiBufferSource source,float delta,boolean hand){
  FRAME.remove();if(shader==null||!(source instanceof MultiBufferSource.BufferSource b))return;
  Station s=find(p);if(s==null)return;
  float work=s.kineticPower?s.work+Math.min(5,Math.max(0,p.level().getGameTime()+delta-s.workTick))*s.rate:p.level().getGameTime()+delta-s.start;
  float t=Math.max(0,Math.min(1,work/s.duration));
  FRAME.set(new Frame(p,s,b,pose,t,hand));
 }
 public static void finish(){Frame f=FRAME.get();try{if(f!=null)flush(f,f.body);}finally{FRAME.remove();ARMOR.remove();}}
 private static void flush(Frame f,Map<RenderType,RenderType> map){for(RenderType t:map.values())f.source.endBatch(t);map.clear();}
 public static RenderType body(RenderType original){
  Frame f=FRAME.get();if(f==null||original==null||original.format()!=DefaultVertexFormat.NEW_ENTITY||original.toString().contains("traskin_wave"))return original;
  return f.body.computeIfAbsent(original,x->new SurfaceType(x,f,0));
 }
 public static boolean armorActive(net.minecraft.world.entity.LivingEntity p,MultiBufferSource source){
  Frame f=FRAME.get();return f!=null&&!f.hand&&f.player==p&&source==f.source&&(!f.station.equip()||f.station.scanMask!=0)&&ARMOR.get()==null;
 }
 public static void renderArmor(net.minecraft.world.entity.LivingEntity p,java.util.function.Consumer<MultiBufferSource> draw){
  Frame f=FRAME.get();if(f==null)return;
  // Flush the skin before layering armor. Every pass keeps the original texture/render state.
  flush(f,f.body);
  try{
   for(int side:f.station.equip()?new int[]{-1,1}:new int[]{0}){
    Map<RenderType,RenderType> map=side<0?f.old:f.next;if(side!=0){var c=TechPlatform.cosmetics(f.player,true);ARMOR.set(new ArmorView(f.player,f.station,side,c==null?null:c.identity()));}
    MultiBufferSource wrapped=original->{if(original.format()!=DefaultVertexFormat.NEW_ENTITY)return DISCARD;
     return f.source.getBuffer(map.computeIfAbsent(original,x->new SurfaceType(x,f,side)));};
    try{draw.accept(wrapped);}finally{ARMOR.remove();flush(f,map);}
   }
  }finally{ARMOR.remove();}
 }
 public static ItemStack override(Player p,EquipmentSlot slot){
  ArmorView a=ARMOR.get();if(a==null||a.player()!=p)return null;
  for(int i=0;i<4;i++)if(Station.SLOTS[i]==slot)return a.station().renderGear.get(i+(a.side()>0?4:0));return null;
 }
 public static ItemStack overrideCosmetic(Object handler,int index){
  ArmorView a=ARMOR.get();if(a==null||a.cosmeticHandler()!=handler||index<0||index>=4)return null;
  return a.station().renderGear.get(3-index+(a.side()>0?4:0));
 }
 private static final class SurfaceType extends RenderType{
  SurfaceType(RenderType original,Frame f,int side){
   super("tratech_surface",original.format(),original.mode(),256,false,false,()->{
    original.setupRenderState();RenderSystem.setShader(()->shader);
    ShaderInstance s=shader;if(s==null)return;
    put(s,"WavePlane",f.plane[0],f.plane[1],f.plane[2],f.plane[3]);
    put(s,"ScanProgress",f.progress);put(s,"ScanSide",(float)side);
    put(s,"ScanMode",f.station.equip()?1f:0f);
    put(s,"Intensity",f.station.intensity/255f);
    rgb(s,"Primary",f.station.primary);rgb(s,"Secondary",f.station.secondary);
   },original::clearRenderState);
  }
  static void put(ShaderInstance s,String name,float value){var u=s.getUniform(name);if(u!=null)u.set(value);}
  static void put(ShaderInstance s,String name,float a,float b,float c,float d){var u=s.getUniform(name);if(u!=null)u.set(a,b,c,d);}
  static void rgb(ShaderInstance s,String name,int rgb){var u=s.getUniform(name);if(u!=null)u.set((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f);}
 }
}
