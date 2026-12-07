package dev.traskin;
import java.util.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
public final class ClientSkins {
 private static final Map<UUID,Entry> skins=new HashMap<>();
 private static Entry preview; private static boolean previewScope;
 private static Entry entry(UUID id){return previewScope&&preview!=null&&preview.packet.player().equals(id)?preview:skins.get(id);}
 private static final class Entry {
  SkinPacket packet; byte[] from; long start=System.nanoTime(); DynamicTexture atlas;
  ResourceLocation atlasId, finalId, previousId; RenderType type, handType; boolean failed; int last=-1; String previousModel="keep"; final float[] plane={0,1,0,0}, handPlane={0,-.5f,0,.75f}; float frameProgress; boolean handPass; boolean bodyPass;
  final int[] effect; final int visualDuration;
  Entry(SkinPacket p,byte[] old){this(p,old,null,0,false);}
  Entry(SkinPacket p,byte[] old,int[] server,long delay,boolean authoritative){packet=p;from=old;effect=p.duration()>0?(authoritative?ClientEffects.validated(server):ClientEffects.snapshot()):null;visualDuration=authoritative?p.duration():effect!=null&&effect[6]>0?effect[6]:p.duration();if(authoritative)start+=Math.max(-5000,Math.min(1000,delay))*1000000L;}
  int direction(){return effect!=null&&effect[5]>=0?effect[5]:packet.direction();}
  float progress(){return visualDuration<=0?1:Math.max(0,Math.min(1,(System.nanoTime()-start)/1000000f/visualDuration));}
  void dispose(){var manager=Minecraft.getInstance().getTextureManager();if(atlasId!=null)manager.release(atlasId);if(finalId!=null)manager.release(finalId);if(previousId!=null)manager.release(previousId);}
 }
 public static void receive(SkinPacket p){receive(p,null,0,false);}
 public static void receiveProfile(SkinPacket p,int[] effect,long delay){receive(p,effect,delay,true);}
 private static void receive(SkinPacket p,int[] effect,long delay,boolean authoritative){
  if(p.duration()<0||p.duration()>5000||p.png().length>65536)return;
  Entry old=skins.remove(p.player());byte[] previous=old==null?new byte[0]:old.packet.png();
  Entry next=new Entry(p,previous,effect,delay,authoritative);
  if(old!=null){next.previousModel=old.packet.png().length==0?"keep":old.packet.model();old.dispose();}
  if(p.png().length==0&&p.duration()==0)return;
  skins.put(p.player(),next);
 }
 public static void clear(){stopPreview();skins.values().forEach(Entry::dispose);skins.clear();}
 public static String model(UUID id){Entry e=entry(id);return e==null?"keep":e.progress()<1?e.previousModel:e.packet.png().length==0?"keep":e.packet.model();}
 private static NativeImage read(byte[] png,ResourceLocation vanilla)throws Exception{
  if(png.length>0)return NativeImage.read(png);
  var mc=Minecraft.getInstance();
  var res=mc.getResourceManager().getResource(vanilla);
  if(res.isPresent()){try(var in=res.get().open()){return NativeImage.read(in);}}
  var tex=mc.getTextureManager().getTexture(vanilla);tex.bind();
  if(org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH)!=64||org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT)!=64)throw new IllegalArgumentException("Unexpected original texture dimensions");
  NativeImage image=new NativeImage(64,64,false);
  try{image.downloadTexture(0,false);return image;}catch(Exception e){image.close();throw e;}
 }
 private static boolean valid(NativeImage n){return n.getWidth()==64&&n.getHeight()==64;}
 private static void initialize(Entry e,ResourceLocation vanilla){
  if(e.failed)return;
  try{
   var tm=Minecraft.getInstance().getTextureManager();
   if(e.packet.png().length>0&&e.finalId==null){
    NativeImage image=NativeImage.read(e.packet.png());if(!valid(image)){image.close();throw new IllegalArgumentException("Invalid skin size");}
    e.finalId=tm.register("traskin_final",new DynamicTexture(image));
   }
   if(e.from.length>0&&e.previousId==null&&e.progress()<1){NativeImage image=NativeImage.read(e.from);if(!valid(image)){image.close();throw new IllegalArgumentException("Previous skin size");}e.previousId=tm.register("traskin_previous",new DynamicTexture(image));}
   if(e.atlas==null&&e.progress()<1){
    try(NativeImage a=read(e.from,vanilla);NativeImage b=read(e.packet.png(),vanilla)){
     if(!valid(a)||!valid(b))throw new IllegalArgumentException("Skin size");
     NativeImage image=new NativeImage(64,256,true);
     for(int y=0;y<64;y++)for(int x=0;x<64;x++){image.setPixelRGBA(x,y,a.getPixelRGBA(x,y));image.setPixelRGBA(x,y+64,b.getPixelRGBA(x,y));}
     e.atlas=new DynamicTexture(image);e.atlasId=tm.register("traskin_atlas",e.atlas);e.type=SkinRenderType.make(e.atlasId,e.plane,e.effect!=null);e.handType=SkinRenderType.make(e.atlasId,e.handPlane,e.effect!=null);
    }
   }
  }catch(Exception ex){e.failed=true;System.err.println("[TRASkin] texture: "+ex);}
 }
 public static ResourceLocation texture(AbstractClientPlayer p,ResourceLocation vanilla){
  Entry e=entry(p.getUUID());if(e==null)return vanilla;
  initialize(e,vanilla);
  float t=(e.handPass||e.bodyPass)?e.frameProgress:e.progress();
  if(t>=1)return e.finalId==null?vanilla:e.finalId;
  return e.previousId==null?vanilla:e.previousId;
 }
 /** Both the main player renderer and hand renderer resolve the same visible skin.
  * Keep vanilla render layers intact whenever there is no replacement.
  */
 public static RenderType handRenderType(AbstractClientPlayer player,RenderType vanilla,boolean sleeve){
  RenderType wave=active(player);
  if(wave!=null)return wave;
  ResourceLocation original=ClientPlatform.original(player);
  ResourceLocation displayed=texture(player,original);
  if(displayed.equals(original))return vanilla;
  return sleeve?RenderType.entityTranslucent(displayed):RenderType.entitySolid(displayed);
 }
 public static RenderType active(AbstractClientPlayer p){
  Entry e=entry(p.getUUID());if(e==null||SkinRenderType.shader==null||e.failed)return null;
  float t=(e.handPass||e.bodyPass)?e.frameProgress:e.progress();if(t>=1||(!e.handPass&&!e.bodyPass))return null;
  initialize(e,ClientPlatform.original(p));if(e.atlas==null)return null;
  int q=Math.round(t*65535);if(q!=e.last){
   NativeImage im=e.atlas.getPixels();
   im.setPixelRGBA(0,128,0xff000000|((q>>8)<<8)|(q&255));
   im.setPixelRGBA(1,128,0xff000000|(e.packet.gold()<<16)|(e.packet.electric()<<8)|e.packet.glow());
   im.setPixelRGBA(2,128,0xff000000|e.direction());
   if(e.effect!=null){
    int[] a=e.effect;
    im.setPixelRGBA(1,128,0xff000000|(e.packet.gold()<<16)|(a[4]<<8)|a[3]);
    im.setPixelRGBA(3,128,0xff000000|a[0]|(a[7]<<8));
    im.setPixelRGBA(4,128,abgr(a[1]));im.setPixelRGBA(5,128,abgr(a[2]));
   }
   e.atlas.upload();e.last=q;
  }
  return e.handPass?e.handType:e.type;
 }
 /** Positions in NEW_ENTITY have already been multiplied by the CPU pose stack.
  * Invert its root to obtain a player-local height plane, not a UV-derived guess.
  */
 public static void begin(AbstractClientPlayer p,com.mojang.blaze3d.vertex.PoseStack pose,boolean hand){
  Entry e=entry(p.getUUID());if(e==null)return;
  e.frameProgress=e.progress();e.handPass=hand;e.bodyPass=!hand;
  org.joml.Matrix4f inverse=new org.joml.Matrix4f(pose.last().pose()).invert();
  float[] target=hand?e.handPlane:e.plane;
  float factor=hand?-.5f:1f/Math.max(.5f,p.getBbHeight());
  target[0]=inverse.m01()*factor;target[1]=inverse.m11()*factor;target[2]=inverse.m21()*factor;
  target[3]=inverse.m31()*factor+(hand?.75f:0f);
 }
 public static void finish(AbstractClientPlayer p,net.minecraft.client.renderer.MultiBufferSource buffers,boolean hand){
  Entry e=entry(p.getUUID());if(e==null)return;
  RenderType type=hand?e.handType:e.type;
  // Flush this draw before reusing the atlas or plane for a different camera/pose.
  if(type!=null&&buffers instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource source)source.endBatch(type);
  if(hand)e.handPass=false;else e.bodyPass=false;
 }
 private static int abgr(int rgb){return 0xff000000|((rgb&255)<<16)|(rgb&0xff00)|((rgb>>16)&255);}
 public static boolean startPreview(byte[] png){
  var player=Minecraft.getInstance().player;if(player==null||png==null||png.length>65536)return false;
  stopPreview();Entry actual=skins.get(player.getUUID());
  byte[] from=actual==null?new byte[0]:actual.packet.png();
  preview=new Entry(new SkinPacket(player.getUUID(),png,"keep",1500,204,217,153,0),from);
  return true;
 }
 public static void renderPreview(Runnable draw){boolean old=previewScope;previewScope=true;try{draw.run();}finally{previewScope=old;}}
 public static void stopPreview(){if(preview!=null){preview.dispose();preview=null;}}
 public static void arcs(AbstractClientPlayer p,com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers){
  Entry e=entry(p.getUUID());if(e==null||e.progress()>=1||p.isInvisible()||p.isSpectator())return;
  float t=e.progress();
  if(e.effect!=null&&ClientEffects.draw(new Object[]{pose,buffers,t,p.getBbHeight(),e.effect.clone(),e.direction(),p.getUUID(),e.visualDuration})){
   if(e.effect[7]!=0&&e.effect[0]!=0&&e.effect[4]>0){
    SkinPacket q=new SkinPacket(e.packet.player(),e.packet.png(),e.packet.model(),e.visualDuration,e.effect[3],e.effect[4],e.packet.gold(),e.direction());
    EnergyArcs.draw(pose,buffers,q,t,p.getBbHeight());
   }
   return;
  }
  if(e.packet.electric()>0)EnergyArcs.draw(pose,buffers,e.packet,t,p.getBbHeight());
 }
 public static void tick(){
  var it=skins.entrySet().iterator();
  while(it.hasNext()){Entry e=it.next().getValue();if(e.progress()>=1&&e.atlasId!=null){Minecraft.getInstance().getTextureManager().release(e.atlasId);e.atlasId=null;e.atlas=null;e.type=null;e.handType=null;}if(e.progress()>=1&&e.previousId!=null){Minecraft.getInstance().getTextureManager().release(e.previousId);e.previousId=null;}if(e.progress()>=1&&e.packet.png().length==0){e.dispose();it.remove();}}
 }
}
