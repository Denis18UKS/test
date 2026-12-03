package dev.traskin;
import java.util.Random;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
/** Real depth-tested 3D ribbon geometry, not a particle system. */
final class EnergyArcs {
 static void draw(PoseStack pose,MultiBufferSource buffers,SkinPacket p,float t,float height){
  float fade=Math.min(1,Math.min(t/.08f,(1-t)/.10f));
  if(fade<=0)return;
  float wave=-.16f+1.32f*t; if(p.direction()==1)wave=1-wave;
  var b=buffers.getBuffer(RenderType.lightning()); Matrix4f m=pose.last().pose();
  long tick=(long)(t*p.duration()/48);
  Random random=new Random(p.player().getLeastSignificantBits()^tick*0x9E3779B97F4A7C15L);
  int n=p.direction()==2?6:5;
  for(int arc=0;arc<n;arc++){
   float center=p.direction()==2?.5f+(arc%2==0?1:-1)*Math.max(0,wave)*.5f:wave;
   float originY=center*height+(random.nextFloat()-.5f)*.24f;
   double phase=random.nextDouble()*Math.PI*2+t*9;
   boolean gold=random.nextInt(256)<p.gold();
   int r=gold?255:105,g=gold?182:218,blue=gold?65:255;
   float strength=p.electric()/255f*fade;
   Vector3f last=null;
   for(int i=0;i<17;i++){
    double angle=phase+i*.20;
    float rad=.35f+.17f*random.nextFloat();
    float y=originY+(i-8)*.026f+(random.nextFloat()-.5f)*.13f;
    if(y<.02f||y>height+.1f){last=null;continue;}
    Vector3f next=new Vector3f((float)Math.cos(angle)*rad,y,(float)Math.sin(angle)*rad);
    if(last!=null){
     // Crossed soft halo ribbons plus a bright, thin core.
     ribbon(b,m,last,next,.055f,r,g,blue,(int)(32*strength*p.glow()/255f));
     ribbon(b,m,last,next,.025f,r,g,blue,(int)(85*strength));
     ribbon(b,m,last,next,.007f,245,251,255,(int)(235*strength));
    }
    last=next;
   }
  }
 }
 private static void ribbon(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,float w,int r,int g,int blue,int alpha){
  if(alpha<=0)return;
  Vector3f d=new Vector3f(c).sub(a); if(d.lengthSquared()<.000001f)return;d.normalize();
  Vector3f side=new Vector3f(d).cross(0,1,0); if(side.lengthSquared()<.001f)side.set(1,0,0); side.normalize().mul(w);
  Vector3f up=new Vector3f(d).cross(side).normalize().mul(w);
  quad(b,m,a,c,side,r,g,blue,alpha);quad(b,m,a,c,up,r,g,blue,alpha);
 }
 private static void quad(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,Vector3f side,int r,int g,int blue,int alpha){
  vertex(b,m,new Vector3f(a).add(side),r,g,blue,0);vertex(b,m,a,r,g,blue,alpha);
  vertex(b,m,c,r,g,blue,alpha);vertex(b,m,new Vector3f(c).add(side),r,g,blue,0);
  vertex(b,m,a,r,g,blue,alpha);vertex(b,m,new Vector3f(a).sub(side),r,g,blue,0);
  vertex(b,m,new Vector3f(c).sub(side),r,g,blue,0);vertex(b,m,c,r,g,blue,alpha);
 }
 private static void vertex(VertexConsumer b,Matrix4f m,Vector3f p,int r,int g,int blue,int a){ClientPlatform.vertex(b,m,p.x,p.y,p.z,r,g,blue,a);}
}
