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
 private static final class Entry {
  SkinPacket packet; byte[] from; long start=System.nanoTime(); DynamicTexture atlas;
  ResourceLocation atlasId, finalId; RenderType type; boolean failed; int last=-1;
  Entry(SkinPacket p,byte[] old){packet=p;from=old;}
  float progress(){return packet.duration()<=0?1:Math.min(1,(System.nanoTime()-start)/1000000f/packet.duration());}
  void dispose(){var manager=Minecraft.getInstance().getTextureManager();if(atlasId!=null)manager.release(atlasId);if(finalId!=null)manager.release(finalId);}
 }
 public static void receive(SkinPacket p){
  if(p.duration()<0||p.duration()>5000||p.png().length>65536)return;
  Entry old=skins.remove(p.player());byte[] previous=old==null?new byte[0]:old.packet.png();
  if(old!=null)old.dispose();
  if(p.png().length==0&&p.duration()==0)return;
  skins.put(p.player(),new Entry(p,previous));
 }
 public static void clear(){skins.values().forEach(Entry::dispose);skins.clear();}
 public static String model(UUID id){Entry e=skins.get(id);return e==null||e.progress()<1||e.packet.png().length==0?"keep":e.packet.model();}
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
   if(e.atlas==null&&e.progress()<1){
    try(NativeImage a=read(e.from,vanilla);NativeImage b=read(e.packet.png(),vanilla)){
     if(!valid(a)||!valid(b))throw new IllegalArgumentException("Skin size");
     NativeImage image=new NativeImage(64,256,true);
     for(int y=0;y<64;y++)for(int x=0;x<64;x++){image.setPixelRGBA(x,y,a.getPixelRGBA(x,y));image.setPixelRGBA(x,y+64,b.getPixelRGBA(x,y));}
     e.atlas=new DynamicTexture(image);e.atlasId=tm.register("traskin_atlas",e.atlas);e.type=SkinRenderType.make(e.atlasId);
    }
   }
  }catch(Exception ex){e.failed=true;System.err.println("[TRASkin] texture: "+ex);}
 }
 public static ResourceLocation texture(AbstractClientPlayer p,ResourceLocation vanilla){
  Entry e=skins.get(p.getUUID());if(e==null)return vanilla;
  initialize(e,vanilla);
  if(e.progress()>=1)return e.finalId==null?vanilla:e.finalId;
  return vanilla;
 }
 public static RenderType active(AbstractClientPlayer p){
  Entry e=skins.get(p.getUUID());if(e==null||SkinRenderType.shader==null||e.failed)return null;
  float t=e.progress();if(t>=1)return null;
  initialize(e,ClientPlatform.original(p));if(e.atlas==null)return null;
  int q=Math.round(t*65535);if(q!=e.last){
   NativeImage im=e.atlas.getPixels();
   im.setPixelRGBA(0,128,0xff000000|((q>>8)<<8)|(q&255));
   im.setPixelRGBA(1,128,0xff000000|(e.packet.gold()<<16)|(e.packet.electric()<<8)|e.packet.glow());
   im.setPixelRGBA(2,128,0xff000000|e.packet.direction());
   e.atlas.upload();e.last=q;
  }
  return e.type;
 }
 public static void arcs(AbstractClientPlayer p,com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers){
  Entry e=skins.get(p.getUUID());if(e==null||e.progress()>=1||e.packet.electric()==0||p.isInvisible()||p.isSpectator())return;
  EnergyArcs.draw(pose,buffers,e.packet,e.progress(),p.getBbHeight());
 }
 public static void tick(){
  var it=skins.entrySet().iterator();
  while(it.hasNext()){Entry e=it.next().getValue();if(e.progress()>=1&&e.atlasId!=null){Minecraft.getInstance().getTextureManager().release(e.atlasId);e.atlasId=null;e.atlas=null;e.type=null;}if(e.progress()>=1&&e.packet.png().length==0){e.dispose();it.remove();}}
 }
}
