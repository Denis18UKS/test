package dev.traskin.effects;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;
/** Procedural world-space effect geometry. Not Minecraft's particle engine. */
final class Geometry {
 static void draw(Object[] args){
  PoseStack pose=(PoseStack)args[0];MultiBufferSource buffers=(MultiBufferSource)args[1];float t=(Float)args[2],height=(Float)args[3];int[] p=(int[])args[4];int dir=(Integer)args[5];UUID id=(UUID)args[6];
  float fade=Math.min(1,Math.min(t/.08f,(1-t)/.10f))*p[4]/255f;if(fade<=0)return;
  float phase=-.16f+1.32f*t;
  float y=dir==1?1-phase:phase;
  VertexConsumer b=buffers.getBuffer(RenderType.lightning());Matrix4f m=pose.last().pose();
  Random r=new Random(id.getLeastSignificantBits()^((p[0]==0||p[0]==4)?(long)(t*60):17));
  int style=p[0],n=style==1?24:style==4?18:style==2?16:style==7?4:6;
  for(int j=0;j<n;j++){
   float center=dir==2?.5f+(j%2==0?1:-1)*Math.max(0,phase)*.5f:y;
   float yy=center*height+(r.nextFloat()-.5f)*.38f;
   double a=r.nextDouble()*Math.PI*2+t*(style==7?5:style==1?4:8);
   float radius=.35f+r.nextFloat()*.17f;
   int color=j%3==0?p[2]:p[1];
   int alpha=(int)(fade*(style==3||style==6?125:205));
   if(style==1||style==2||style==4){
    if(yy<0||yy>height+.15f)continue;
    float x=(float)Math.cos(a)*radius,z=(float)Math.sin(a)*radius;
    float size=style==1?.024f+.026f*r.nextFloat():.045f+.045f*r.nextFloat();
    if(style==4){x=Math.round(x*12)/12f;yy=Math.round(yy*15)/15f;z=Math.round(z*12)/12f;}
    Vector3f centerV=new Vector3f(x,yy,z);
    if(style==1){line(b,m,new Vector3f(centerV).add(-size,0,0),new Vector3f(centerV).add(size,0,0),.007f,color,alpha,p[3]);line(b,m,new Vector3f(centerV).add(0,-size,0),new Vector3f(centerV).add(0,size,0),.007f,p[2],alpha,p[3]);}
    else {Vector3f u=new Vector3f((float)Math.sin(a)*size,0,-(float)Math.cos(a)*size);Vector3f v=new Vector3f(0,size,0);quad(b,m,new Vector3f(centerV).sub(u).sub(v),new Vector3f(centerV).add(u).sub(v),new Vector3f(centerV).add(u).add(v),new Vector3f(centerV).sub(u).add(v),color,alpha/2); }
    continue;
   }
   Vector3f prev=null;
   int steps=style==7?48:20;
   for(int i=0;i<=steps;i++){
    float q=i/(float)steps;double ang=a+q*(style==7?Math.PI*2:style==3?1.8:style==6?2.9:style==5?.7:3.0);
    float rad=radius;float h=yy;
    switch(style){
     case 0 -> {rad+=(r.nextFloat()-.5f)*.16f;h+=(q-.5f)*.40f+(r.nextFloat()-.5f)*.11f;}
     case 3 -> {rad+=.06f*(float)Math.sin(q*7+t*9);h+=(q-.5f)*.65f;}
     case 5 -> {rad+=.10f*(float)Math.sin(q*10+t*20);h+=q*.55f-.15f;}
     case 6 -> {rad+=.09f*(float)Math.sin(q*9+t*8);h+=(q-.5f)*.48f;}
     case 7 -> {rad=.43f+j*.035f;h+=.12f*(float)Math.sin(ang*2+j);}
    }
    if(h<0||h>height+.15f){prev=null;continue;}
    Vector3f v=new Vector3f((float)Math.cos(ang)*rad,h,(float)Math.sin(ang)*rad);
    if(prev!=null)line(b,m,prev,v,style==3?.035f:style==5?.022f:style==6?.046f:.008f,color,alpha,p[3]);
    prev=v;
   }
  }
 }
 private static void line(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,float w,int color,int alpha,int glow){
  Vector3f d=new Vector3f(c).sub(a);if(d.lengthSquared()<1e-8f)return;d.normalize();Vector3f side=new Vector3f(d).cross(0,1,0);if(side.lengthSquared()<1e-6f)side.set(1,0,0);side.normalize();Vector3f up=new Vector3f(d).cross(side).normalize();
  ribbon(b,m,a,c,new Vector3f(side).mul(w*4),color,alpha*glow/850);ribbon(b,m,a,c,new Vector3f(up).mul(w*4),color,alpha*glow/850);
  ribbon(b,m,a,c,new Vector3f(side).mul(w),color,alpha);ribbon(b,m,a,c,new Vector3f(up).mul(w),color,alpha);
 }
 private static void ribbon(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,Vector3f s,int col,int alpha){
  vert(b,m,new Vector3f(a).add(s),col,0);vert(b,m,a,col,alpha);vert(b,m,c,col,alpha);vert(b,m,new Vector3f(c).add(s),col,0);
  vert(b,m,a,col,alpha);vert(b,m,new Vector3f(a).sub(s),col,0);vert(b,m,new Vector3f(c).sub(s),col,0);vert(b,m,c,col,alpha);
 }
 private static void quad(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,Vector3f d,Vector3f e,int col,int alpha){vert(b,m,a,col,alpha);vert(b,m,c,col,alpha);vert(b,m,d,col,alpha);vert(b,m,e,col,alpha);}
 private static void vert(VertexConsumer b,Matrix4f m,Vector3f v,int col,int alpha){EffectPlatform.vertex(b,m,v.x,v.y,v.z,(col>>16)&255,(col>>8)&255,col&255,Math.min(255,Math.max(0,alpha)));}
}
