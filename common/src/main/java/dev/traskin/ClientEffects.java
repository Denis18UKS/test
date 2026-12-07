package dev.traskin;
import java.util.function.*;
import net.minecraft.client.renderer.ShaderInstance;
/** Optional client-side extension ABI. No network traffic or dedicated-server linkage. */
public final class ClientEffects {
 private static Supplier<int[]> profiles;
 private static Supplier<ShaderInstance> shader;
 private static Consumer<Object[]> geometry;
 private ClientEffects(){}
 public static void install(Supplier<int[]> p,Supplier<ShaderInstance> s,Consumer<Object[]> g){
  profiles=p;shader=s;geometry=g;
 }
 static ShaderInstance shader(){return shader==null?null:shader.get();}
 static int[] snapshot(){
  if(profiles==null||shader()==null)return null;
  try{
   return validated(profiles.get());
  }catch(RuntimeException e){return null;}
 }
 static int[] validated(int[] a){
  if(a==null||a.length!=8)return null;a=a.clone();
   a[0]=clamp(a[0],0,65);a[1]&=0xffffff;a[2]&=0xffffff;a[3]=clamp(a[3],0,255);a[4]=clamp(a[4],0,255);
   a[5]=clamp(a[5],-1,2);a[6]=a[6]==0?0:clamp(a[6],500,5000);a[7]=a[7]==0?0:1;return a;
 }
 private static int clamp(int x,int a,int b){return Math.max(a,Math.min(x,b));}
 static boolean draw(Object[] args){if(geometry==null||shader()==null)return false;geometry.accept(args);return true;}
 public static boolean startPreview(byte[] png){return ClientSkins.startPreview(png);}
 public static void renderPreview(Runnable draw){ClientSkins.renderPreview(draw);}
 public static void stopPreview(){ClientSkins.stopPreview();}
}
