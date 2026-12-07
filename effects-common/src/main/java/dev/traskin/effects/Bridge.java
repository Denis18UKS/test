package dev.traskin.effects;
import java.lang.reflect.Method;
import java.util.function.*;
import net.minecraft.client.renderer.ShaderInstance;
final class Bridge {
 static ShaderInstance shader;
 static Settings previewProfile;
 static boolean ready;
 static java.util.function.Function<Settings,Boolean> serverSave=s->false;
 static java.util.function.BooleanSupplier serverConnected=()->false;
 static Runnable openProfiles=()->{};
 private static Method preview,render,stop;
 static void init(){
  Settings.load();
  try{
   Class<?> api=Class.forName("dev.traskin.ClientEffects");
   api.getMethod("install",Supplier.class,Supplier.class,Consumer.class).invoke(null,(Supplier<int[]>)()->(previewProfile==null?Settings.active:previewProfile).snapshot(),(Supplier<ShaderInstance>)()->shader,(Consumer<Object[]>)Geometry::draw);
   preview=api.getMethod("startPreview",byte[].class);render=api.getMethod("renderPreview",Runnable.class);stop=api.getMethod("stopPreview");ready=true;
  }catch(ReflectiveOperationException e){System.err.println("[TRASkin Effects] Base TRASkin 1.0.4+ required: "+e);}
 }
 static boolean preview(Settings a){try{return previewSkin(a,demoSkin(a));}catch(Exception e){return false;}}
 static boolean previewSkin(Settings a,byte[] png){
  if(!ready||shader==null)return false;
  previewProfile=a.copy();
  try{return Boolean.TRUE.equals(preview.invoke(null,(Object)png));}
  catch(Exception e){System.err.println("[TRASkin Effects] Preview: "+e);return false;}
  finally{previewProfile=null;}
 }
 static void render(Runnable draw){if(!ready){draw.run();return;}try{render.invoke(null,draw);}catch(ReflectiveOperationException e){System.err.println("[TRASkin Effects] Preview render: "+e);}}
 static void stop(){if(ready)try{stop.invoke(null);}catch(ReflectiveOperationException e){System.err.println("[TRASkin Effects] "+e);}}
 private static byte[] demoSkin(Settings a)throws Exception{
  var image=new java.awt.image.BufferedImage(64,64,java.awt.image.BufferedImage.TYPE_INT_ARGB);
  var g=image.createGraphics();
  int[][] areas={{0,0,32,16},{0,16,16,16},{16,16,24,16},{40,16,16,16},{16,48,16,16},{32,48,16,16}};
  for(int[] area:areas){g.setColor(new java.awt.Color(a.primary));g.fillRect(area[0],area[1],area[2],area[3]);g.setColor(new java.awt.Color(a.secondary));for(int y=area[1]+3;y<area[1]+area[3];y+=6)g.fillRect(area[0],y,area[2],2);}
  g.setColor(new java.awt.Color(0x171f2d));g.fillRect(8,10,8,2);g.setColor(new java.awt.Color(a.secondary));g.fillRect(9,10,2,1);g.fillRect(13,10,2,1);g.dispose();
  var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",out);return out.toByteArray();
 }
}
