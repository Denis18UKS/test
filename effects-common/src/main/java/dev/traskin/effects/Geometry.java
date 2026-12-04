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
  if(p[0]>=8){expanded(b,m,p,t,height,dir,y,fade,r);return;}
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
 private static Vector3f polar(double a,float radius,float y){return new Vector3f((float)Math.cos(a)*radius,y,(float)Math.sin(a)*radius);}
 private static void ring(VertexConsumer b,Matrix4f m,float rad,float y,double start,int sides,float tilt,int color,int alpha,int glow){
  Vector3f prev=null;for(int i=0;i<=sides;i++){double a=start+i*Math.PI*2/sides;Vector3f v=polar(a,rad,y+tilt*(float)Math.sin(a));if(prev!=null)line(b,m,prev,v,.008f,color,alpha,glow);prev=v;}
 }
 private static void box(VertexConsumer b,Matrix4f m,Vector3f v,float s,int col,int alpha){
  Vector3f[] a=new Vector3f[8];for(int i=0;i<8;i++)a[i]=new Vector3f(v).add((i&1)==0?-s:s,(i&2)==0?-s:s,(i&4)==0?-s:s);
  int[][] faces={{0,1,3,2},{4,6,7,5},{0,4,5,1},{2,3,7,6},{0,2,6,4},{1,5,7,3}};
  for(int[] q:faces)quad(b,m,a[q[0]],a[q[1]],a[q[2]],a[q[3]],col,alpha);
 }
 private static void crystal(VertexConsumer b,Matrix4f m,Vector3f v,float s,int col,int alpha){
  Vector3f top=new Vector3f(v).add(0,s*2,0),bottom=new Vector3f(v).add(0,-s,0);
  for(int i=0;i<4;i++){Vector3f a=new Vector3f(v).add(polar(i*Math.PI/2,s,0)),c=new Vector3f(v).add(polar((i+1)*Math.PI/2,s,0));quad(b,m,top,a,c,top,col,alpha);quad(b,m,bottom,c,a,bottom,col,alpha/2);}
 }
 private static void outline(VertexConsumer b,Matrix4f m,float x,float y,float z,float w,float h,float depth,int color,int alpha,int glow){
  Vector3f[] a=new Vector3f[8];for(int i=0;i<8;i++)a[i]=new Vector3f(x+((i&1)==0?-w:w),y+((i&2)==0?0:h),z+((i&4)==0?-depth:depth));
  for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0)line(b,m,a[i],a[i|bit],.004f,color,alpha,glow);
 }
 private static void expanded(VertexConsumer b,Matrix4f m,int[] p,float t,float height,int dir,float y,float fade,Random r){
  int s=p[0],alpha=(int)(fade*210),glow=p[3];float mid=Math.max(.02f,Math.min(height+.08f,(dir==2?.5f:y)*height));
  if(s==11||s==14||s==16||s==20||s==22||s==23){
   int rings=s==14?2:s==16?4:3;
   for(int i=0;i<rings;i++){float yy=mid+(i-(rings-1)*.5f)*.16f;float rad=s==16?.22f+.65f*Math.abs(2*t-1)+i*.06f:.43f+i*.055f;
    if(dir==2)yy=height*.5f+(i%2==0?1:-1)*t*height*.43f;
    int col=i%2==0?p[1]:p[2];if(s==23)col=java.awt.Color.HSBtoRGB((t+i*.22f)%1f,.75f,1f)&0xffffff;
    ring(b,m,rad,yy,t*(s==11?7:-4)+i,s==20?6:s==14?4:40,s==16?.12f:s==23?.18f:0,col,alpha,glow);
    if(s==11)for(int j=0;j<12;j++){double a=t*7+j*Math.PI/6;Vector3f v=polar(a,rad,yy),q=polar(a+.10,rad+.08f,yy+.045f);line(b,m,v,q,.008f,col,alpha,glow);line(b,m,q,polar(a+.20,rad,yy),.008f,col,alpha,glow);}
   }
   if(s==14)for(int j=0;j<8;j++){double a=j*Math.PI/4;line(b,m,polar(a,.43f,0),polar(a,.43f,Math.min(height,mid)),.004f,p[2],alpha/2,glow);}
   if(s==20)for(int j=0;j<8;j++){double a=j*Math.PI/4+t;Vector3f v=polar(a,.51f,mid);for(int k=0;k<6;k++){double u=k*Math.PI/3,uu=(k+1)*Math.PI/3;Vector3f q=new Vector3f(v).add((float)Math.cos(u)*.07f,(float)Math.sin(u)*.07f,0),q2=new Vector3f(v).add((float)Math.cos(uu)*.07f,(float)Math.sin(uu)*.07f,0);line(b,m,q,q2,.005f,p[2],alpha,glow);}}
   return;
  }
  if(s==15){ // three time-echo wireframe silhouettes, not cloned entity renderers
   for(int i=1;i<=3;i++){float off=(i-2)*.14f+(float)Math.sin(t*7-i)*.10f;int a=alpha/(i+1),col=i%2==0?p[1]:p[2];
    outline(b,m,off,height*.72f,-i*.06f,.23f,height*.25f,.23f,col,a,glow);
    outline(b,m,off,height*.35f,-i*.06f,.24f,height*.37f,.13f,col,a,glow);
    for(int k=-1;k<=1;k+=2){outline(b,m,off+k*.34f,height*.33f,-i*.06f,.10f,height*.38f,.10f,col,a,glow);outline(b,m,off+k*.12f,0,-i*.06f,.11f,height*.35f,.11f,col,a,glow);}
   }return;
  }
  if(s==8||s==9||s==10||s==12||s==17||s==19||s==25){
   int n=s==10?42:s==25?32:s==12?30:20;
   for(int j=0;j<n;j++){double a=r.nextDouble()*Math.PI*2+t*(s==10?2:5);float center=dir==2?height*.5f+(j%2==0?1:-1)*t*height*.45f:mid;
    float yy=center+(r.nextFloat()-.5f)*(s==10?.85f:.48f);
    if(yy<0||yy>height+.15f)continue;
    float radius=.36f+r.nextFloat()*.19f+(s==12?.32f*(float)Math.sin(t*Math.PI):0);
    int col=j%3==0?p[2]:p[1];Vector3f v=polar(a,radius,yy);float size=.018f+r.nextFloat()*.04f;
    switch(s){
     case 8 -> {float dx=(float)Math.sin(t*30+j)*.11f;box(b,m,new Vector3f(v).add(dx,0,0),size,col,alpha/2);line(b,m,new Vector3f(v).add(-.12f,0,0),new Vector3f(v).add(.12f,0,0),.006f,p[2],alpha,glow);}
     case 9,17 -> crystal(b,m,v,size*(s==17?1.8f:1.2f),col,alpha/2);
     case 10 -> {line(b,m,new Vector3f(v).add(-size,0,0),new Vector3f(v).add(size,0,0),.004f,col,alpha,glow);line(b,m,new Vector3f(v).add(0,-size,0),new Vector3f(v).add(0,size,0),.004f,p[2],alpha,glow);}
     case 12 -> box(b,m,v,size,col,alpha/2);
     case 19 -> {Vector3f tip=new Vector3f(v).add(.04f,.16f,0),base=new Vector3f(v).add(-.04f,-.08f,0);line(b,m,base,tip,.008f,col,alpha,glow);for(int k=0;k<3;k++){Vector3f q=new Vector3f(base).lerp(tip,k*.25f+.2f);line(b,m,q,new Vector3f(q).add(.055f,.025f,0),.008f,p[2],alpha,glow);}}
     case 25 -> {float x=Math.round(v.x*12)/12f;for(int k=0;k<4;k++){float h=yy-k*.038f;Vector3f q=new Vector3f(x,h,v.z);line(b,m,q,new Vector3f(q).add((j+k)%2==0?.025f:0,.022f,0),.005f,col,alpha*(4-k)/4,glow);}}
    }
   }return;
  }
  // Liquid metal, water, corruption and plant tendrils.
  for(int j=0;j<8;j++){double a=j*Math.PI/4+t*(s==13?3:6);Vector3f prev=null;int col=j%3==0?p[2]:p[1];
   for(int i=0;i<=24;i++){float q=i/24f,center=dir==2?height*.5f+(j%2==0?1:-1)*t*height*.45f:mid;
    float yy=center+(q-.5f)*(s==24?.85f:.55f);double theta=a+q*(s==18?5:2.4);float rad=.42f+.08f*(float)Math.sin(q*10+t*12+j);
    if(s==21){rad+=(r.nextFloat()-.5f)*.045f;theta+=(r.nextFloat()-.5f)*.15;}
    if(yy<0||yy>height+.15f){prev=null;continue;}Vector3f v=polar(theta,rad,yy);
    if(prev!=null)line(b,m,prev,v,s==13?.035f:s==18?.025f:.009f,col,alpha*(s==21?1:2)/3,glow);
    if(s==24&&i%5==0){Vector3f end=polar(theta+.13,rad+.09f,yy+.035f);line(b,m,v,end,.016f,p[2],alpha,glow);}
    if(s==21&&i%5==0)line(b,m,v,polar(theta-.2,rad,yy+.12f),.004f,p[2],alpha,glow);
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
