package dev.traskin.technology;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;
/** Procedural world-space effect geometry. Not Minecraft's particle engine. */
final class ScanGeometry {
 static void draw(Object[] args){
  PoseStack pose=(PoseStack)args[0];MultiBufferSource buffers=(MultiBufferSource)args[1];float t=(Float)args[2],height=(Float)args[3];int[] p=(int[])args[4];int dir=(Integer)args[5];UUID id=(UUID)args[6];
  float fade=Math.min(1,Math.min(t/.08f,(1-t)/.10f))*p[4]/255f;if(fade<=0)return;
  float phase=-.16f+1.32f*t;
  float y=dir==1?1-phase:phase;
  VertexConsumer b=buffers.getBuffer(RenderType.lightning());Matrix4f m=pose.last().pose();
  Random r=new Random(id.getLeastSignificantBits()^((p[0]==0||p[0]==4)?(long)(t*60):17));
  if(p[0]>=42){showcase(b,m,p,t,height,dir,fade,r);return;}
  if(p[0]>=26){cinematic(b,m,p,t,height,dir,fade,r);return;}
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
 private static float smooth(float a,float z,float x){float q=Math.max(0,Math.min(1,(x-a)/(z-a)));return q*q*(3-2*q);}
 private static float mix(float a,float b,float q){return a+(b-a)*q;}
 private static void arcPath(VertexConsumer b,Matrix4f m,float rad,float yy,double angle,float sweep,float rise,float ripple,int col,int alpha,int glow,int count,float width){
  Vector3f prev=null;
  for(int i=0;i<=count;i++){float q=i/(float)count;double theta=angle+q*sweep;float rr=rad+ripple*(float)Math.sin(q*15+angle);Vector3f v=polar(theta,rr,yy+rise*(q-.5f)+ripple*(float)Math.cos(q*10+angle));if(prev!=null)line(b,m,prev,v,width,col,(int)(alpha*Math.sin(Math.PI*(q+.03)/1.06)),glow);prev=v;}
 }
 private static void shard(VertexConsumer b,Matrix4f m,Vector3f v,double a,float w,float h,int col,int alpha,int glow){
  Vector3f u=polar(a,w,0),z=new Vector3f(0,h,0);Vector3f p=new Vector3f(v).add(z),q=new Vector3f(v).add(u),r=new Vector3f(v).sub(z),s=new Vector3f(v).sub(u);
  quad(b,m,p,q,r,s,col,alpha/3);line(b,m,p,q,.004f,col,alpha,glow);line(b,m,q,r,.004f,col,alpha,glow);line(b,m,r,s,.004f,col,alpha,glow);line(b,m,s,p,.004f,col,alpha,glow);
 }
 private static void digit(VertexConsumer b,Matrix4f m,Vector3f v,double a,float size,boolean one,int col,int alpha,int glow){
  Vector3f u=polar(a,size,0),up=new Vector3f(0,size*1.6f,0);Vector3f tl=new Vector3f(v).sub(u).add(up),tr=new Vector3f(v).add(u).add(up),br=new Vector3f(v).add(u).sub(up),bl=new Vector3f(v).sub(u).sub(up);
  if(one){line(b,m,new Vector3f(v).add(up),new Vector3f(v).sub(up),.003f,col,alpha,glow);line(b,m,bl,br,.003f,col,alpha,glow);line(b,m,new Vector3f(v).add(up),new Vector3f(tl).sub(new Vector3f(0,size*.6f,0)),.003f,col,alpha,glow);}
  else{line(b,m,tl,tr,.003f,col,alpha,glow);line(b,m,tr,br,.003f,col,alpha,glow);line(b,m,br,bl,.003f,col,alpha,glow);line(b,m,bl,tl,.003f,col,alpha,glow);}
 }
 private static void cinematic(VertexConsumer b,Matrix4f m,int[] p,float t,float height,int dir,float fade,Random r){
  int s=p[0],g=p[3],alpha=(int)(fade*205);
  float q=smooth(.08f,.88f,t),phase=mix(-.16f,1.16f,q);
  float y=Math.max(.02f,Math.min(height+.08f,(dir==1?1-phase:phase)*height));
  float charge=smooth(.02f,.24f,t),release=smooth(.76f,.99f,t),body=charge*(1-release);
  float pulse=(float)Math.exp(-Math.pow((t-.86)*11,2));
  float orbit=mix(.76f,.43f,charge)+release*.32f;
  int A=p[1],B=p[2];
  // Every new style has its own motifs; geometry budget is bounded per player.
  if(s==26){ // opposing streams meet at moving energy front, then eject fragments
   for(int j=0;j<6;j++){float yy=dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y;
    arcPath(b,m,orbit+j*.018f,yy,j*Math.PI/3+t*(j%2==0?9:-9),j%2==0?4.5f:-4.5f,j%2==0?.58f:-.58f,.065f,j%2==0?A:B,alpha,g,22,.012f);}
   for(int j=0;j<10;j++){double a=j*Math.PI/5+t*4;Vector3f v=polar(a,.43f+pulse*.45f,y);shard(b,m,v,a,.027f,.07f,B,(int)(alpha*pulse),g);}
  }else if(s==27){ // concentric radiation field and three-lobed symbol
   for(int j=0;j<4;j++){float age=(t*2+j*.25f)%1f;float yy=dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y;ring(b,m,.4f+age*.48f,yy+(age-.5f)*.18f,t*2+j,36,.05f,j%2==0?A:B,(int)(alpha*(1-age)),g);}
   for(int j=0;j<3;j++){double a=t*3+j*Math.PI*2/3;Vector3f v=polar(a,.52f,y);shard(b,m,v,a,.055f,.09f,B,alpha,g);}
  }else if(s==28){ // projection cage, horizontal scan planes and sparse code fragments
   for(int j=0;j<3;j++){float yy=dir==2?height*.5f+(j-1)*q*height*.4f:y+(j-1)*.12f;ring(b,m,.47f+j*.018f,yy,t*1.3,4,0,j==1?B:A,alpha/(j==1?1:2),g);}
   outline(b,m,0,Math.max(0,y-.3f),0,.46f,.58f,.31f,A,alpha/3,g);
   for(int j=0;j<8;j++){double a=j*Math.PI/4;line(b,m,polar(a,.43f,Math.max(0,y-.45f)),polar(a,.43f,Math.min(height,y+.45f)),.004f,B,alpha/2,g);}
  }else if(s==29){ // fractured rift frames, angular luminous edges
   for(int j=0;j<4;j++){double a=t*3+j*Math.PI/2;float yy=dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y;arcPath(b,m,orbit,yy,a,2.4f,.9f,.09f,j%2==0?A:B,alpha,g,8,.014f);}
   for(int j=0;j<13;j++){double a=r.nextDouble()*Math.PI*2+t*2;float yy=y+(r.nextFloat()-.5f)*.8f;shard(b,m,polar(a,orbit+.12f,yy),a,.045f,.10f,j%3==0?B:A,alpha/2,g);}
  }else if(s==30){ // wind-driven fine grains, gather and scatter
   for(int j=0;j<36;j++){double a=r.nextDouble()*Math.PI*2+t*7;float yy=(dir==2?height*.5f+(j%2==0?1:-1)*q*height*.42f:y)+(r.nextFloat()-.5f)*.58f;float rad=orbit+r.nextFloat()*.25f;Vector3f v=polar(a,rad,yy);box(b,m,v,.008f+r.nextFloat()*.018f,j%4==0?B:A,alpha/2);}
   for(int j=0;j<3;j++)arcPath(b,m,orbit,y,j*2.1+t*6,5.2f,.42f,.055f,A,alpha/3,g,25,.016f);
  }else if(s==31){ // twisting plasma flux, hot filaments and softer outer sheath
   for(int j=0;j<7;j++){float yy=dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y;arcPath(b,m,orbit+j*.014f,yy,t*7+j*.9,4.4f,.7f,.08f,j%2==0?A:B,alpha,g,26,.016f);}
   ring(b,m,.49f+pulse*.4f,y,t*2,36,.08f,B,(int)(alpha*pulse),g);
  }else if(s==32){ // broad faceted shards plus brilliant edges
   for(int j=0;j<22;j++){double a=r.nextDouble()*Math.PI*2+t*2.2;float yy=(dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y)+(r.nextFloat()-.5f)*.7f;float rad=.38f+.25f*body+r.nextFloat()*.15f+release*.38f;shard(b,m,polar(a,rad,yy),a+t*2,.035f+r.nextFloat()*.06f,.06f+r.nextFloat()*.1f,j%3==0?B:A,alpha,g);}
  }else if(s==33){ // travelling wave trains and waveform trace
   for(int j=0;j<5;j++){float age=(t*2.2f+j*.2f)%1;float yy=(dir==2?height*.5f+(j%2==0?1:-1)*q*height*.43f:y)+(age-.5f)*.52f;ring(b,m,.39f+age*.44f,yy,t*4+j,40,.05f*(float)Math.sin(t*20+j),j%2==0?A:B,(int)(alpha*(1-age)),g);}
   arcPath(b,m,.55f,y,t*3,6.28f,0,.09f,B,alpha,g,36,.006f);
  }else if(s==34){ // molten seams, rising sparks and cooling shell fragments
   for(int j=0;j<6;j++){double a=j*1.047+t*2.5;arcPath(b,m,.42f,y,a,2.2f,.65f,.07f,j%2==0?A:B,alpha,g,15,.013f);}
   for(int j=0;j<24;j++){double a=r.nextDouble()*Math.PI*2+t*5;float yy=y+(r.nextFloat()-.35f)*.65f;Vector3f v=polar(a,.42f+r.nextFloat()*.23f,yy);box(b,m,v,.012f+r.nextFloat()*.024f,j%3==0?B:A,alpha/2);}
  }else if(s==35){ // long airy spirals, soft wisps; no block-like particles
   for(int j=0;j<6;j++)arcPath(b,m,orbit+j*.025f,dir==2?height*.5f+(j%2==0?1:-1)*q*height*.42f:y,t*8+j*1.05,6.1f,.88f,.055f,j%2==0?A:B,alpha/2,g,32,.009f);
  }else if(s==36){ // darkening corona, two tilted orbital arcs and golden release
   ring(b,m,.52f,y,t*2,48,.09f,B,alpha,g);ring(b,m,.59f,y,-t*2,48,.16f,A,alpha/2,g);
   for(int j=0;j<12;j++){double a=j*Math.PI/6+t*3;Vector3f v=polar(a,.53f,y),u=polar(a+.05,.53f+.12f*body+.22f*pulse,y+.04f*(float)Math.sin(a));line(b,m,v,u,.007f,B,alpha,g);}
  }else if(s==37){ // actual 3D zero/one glyphs in a rotating data curtain
   for(int j=0;j<14;j++){double a=j*Math.PI*2/14+t*2;for(int k=0;k<4;k++){float yy=(dir==2?height*.5f+(j%2==0?1:-1)*q*height*.42f:y)+(k-1.5f)*.095f;Vector3f v=polar(a,.49f,yy);digit(b,m,v,a+Math.PI/2,.016f,r.nextBoolean(),k==0?B:A,alpha*(4-k)/4,g);}}
  }else if(s==38||s==41){ // horizontal offset bars and glitch fragments; no fullscreen flashing
   int count=s==41?25:17;
   for(int j=0;j<count;j++){double a=r.nextDouble()*Math.PI*2;float yy=y+(r.nextFloat()-.5f)*.72f;float step=(float)Math.sin(t*27+j);Vector3f v=polar(a,.43f+r.nextFloat()*.14f,yy).add(step*.10f,0,0);float w=.04f+r.nextFloat()*.16f;line(b,m,new Vector3f(v).add(-w,0,0),new Vector3f(v).add(w,0,0),.005f,j%2==0?A:B,alpha/2,g);if(s==41&&j%3==0)box(b,m,v,.023f,A,alpha/2);}
   if(s==41){outline(b,m,0,Math.max(0,y-.32f),0,.48f,.64f,.30f,B,(int)(alpha*.45f),g);ring(b,m,.48f+pulse*.32f,y,t*4,4,0,A,(int)(alpha*pulse),g);}
  }else if(s==39){ // ghost wisps and receding silhouette outline
   for(int j=0;j<5;j++)arcPath(b,m,.45f+j*.025f,dir==2?height*.5f+(j%2==0?1:-1)*q*height*.42f:y,t*3+j*1.26,4.1f,.85f,.08f,j%2==0?A:B,alpha/2,g,26,.021f);
   outline(b,m,0,height*.72f,-.09f,.23f,height*.25f,.23f,B,(int)(alpha*body/4),g);
  }else if(s==40){ // dipolar loops and orbiting metal fragments
   for(int j=0;j<6;j++){double a=j*Math.PI/3+t*2;Vector3f prev=null;for(int k=0;k<=32;k++){double u=k*Math.PI*2/32;float rr=.28f+.50f*(float)Math.pow(Math.sin(u*.5),2);Vector3f v=polar(a,rr,height*.5f+.54f*(float)Math.sin(u));if(prev!=null)line(b,m,prev,v,.006f,j%2==0?A:B,alpha*2/3,g);prev=v;}}
   for(int j=0;j<12;j++){double a=j*Math.PI/6+t*5;box(b,m,polar(a,orbit,y+(r.nextFloat()-.5f)*.4f),.022f,j%2==0?A:B,alpha/2);}
  }
 }
 // New styles use deterministic bounded geometry and staged motion, not particle emitters.
 private static void segment(VertexConsumer b,Matrix4f m,Vector3f a,Vector3f c,int color,int alpha,int g){line(b,m,a,c,.006f,color,alpha,g);}
 private static void petal(VertexConsumer b,Matrix4f m,Vector3f v,double a,float w,float h,int c,int alpha,int g){
  Vector3f u=polar(a,w,0),up=new Vector3f(0,h,0),tip=new Vector3f(v).add(up),left=new Vector3f(v).add(u).add(0,h*.35f,0),right=new Vector3f(v).sub(u).add(0,h*.35f,0);
  quad(b,m,v,left,tip,right,c,alpha/3);segment(b,m,v,left,c,alpha,g);segment(b,m,left,tip,c,alpha,g);segment(b,m,tip,right,c,alpha,g);segment(b,m,right,v,c,alpha,g);
 }
 private static void sphere(VertexConsumer b,Matrix4f m,Vector3f center,float radius,int color,int alpha,int g,int n){
  for(int axis=0;axis<3;axis++){Vector3f prev=null;for(int k=0;k<=n;k++){double a=k*Math.PI*2/n;float u=(float)Math.cos(a)*radius,v=(float)Math.sin(a)*radius;Vector3f next=new Vector3f(center).add(axis==0?u:axis==1?u:0,axis==0?0:axis==1?v:u,axis==0?v:axis==1?0:v);if(prev!=null)segment(b,m,prev,next,color,alpha,g);prev=next;}}
 }
 private static void echo(VertexConsumer b,Matrix4f m,float x,float z,float h,int c,int a,int g){
  outline(b,m,x,h*.75f,z,.22f,h*.24f,.22f,c,a,g);outline(b,m,x,h*.39f,z,.23f,h*.36f,.13f,c,a,g);
  for(int j=-1;j<=1;j+=2){outline(b,m,x+j*.33f,h*.37f,z,.10f,h*.36f,.10f,c,a,g);outline(b,m,x+j*.12f,0,z,.11f,h*.39f,.11f,c,a,g);}
 }
 private static void wing(VertexConsumer b,Matrix4f m,float h,float open,int side,boolean dark,int A,int B,int alpha,int g){
  Vector3f root=new Vector3f(side*.12f,h*.64f,.18f);
  for(int j=0;j<7;j++){
   float q=j/6f,span=open*(.40f+q*.50f);
   Vector3f elbow=new Vector3f(side*(.22f+span*.50f),h*(.78f+q*.09f),.27f+span*.16f);
   Vector3f tip=new Vector3f(side*(.22f+span),h*(dark?.90f-q*.20f:.89f-q*.35f),.31f+span*.22f);
   Vector3f low=new Vector3f(tip).add(-side*.15f,-.19f-q*.05f,.04f);
   quad(b,m,root,elbow,tip,low,j%2==0?A:B,alpha/(dark?4:5));
   segment(b,m,root,elbow,A,alpha,g);segment(b,m,elbow,tip,B,alpha,g);segment(b,m,tip,low,A,alpha*2/3,g);segment(b,m,low,root,A,alpha/2,g);
  }
  if(dark){Vector3f a=new Vector3f(side*.16f,h*.93f,0),q=new Vector3f(side*.24f,h*1.07f,-.02f),tip=new Vector3f(side*.32f,h*1.17f,-.06f);line(b,m,a,q,.03f,A,alpha,g);line(b,m,q,tip,.015f,B,alpha,g);}
 }
 private static void showcase(VertexConsumer b,Matrix4f m,int[] p,float t,float h,int dir,float fade,Random r){
  int s=p[0],A=p[1],B=p[2],g=p[3],alpha=(int)(fade*200);
  float q=smooth(.08f,.88f,t),charge=smooth(.03f,.25f,t),release=smooth(.76f,.99f,t),env=charge*(1-release);
  float mid=Math.max(.03f,Math.min(h+.06f,(dir==1?1-mix(-.16f,1.16f,q):dir==2?.5f:mix(-.16f,1.16f,q))*h));
  float rad=.65f-.22f*charge+.33f*release,pulse=(float)Math.exp(-Math.pow((t-.85)*10,2));
  switch(s){
   case 42 -> { // data bars, displaced chunks and restoring scan
    for(int j=0;j<30;j++){double a=r.nextDouble()*Math.PI*2;float yy=mid+(r.nextFloat()-.5f)*.65f;Vector3f v=polar(a,rad,yy).add((float)Math.sin(t*21+j)*.11f,0,0);float w=.035f+r.nextFloat()*.13f;segment(b,m,new Vector3f(v).add(-w,0,0),new Vector3f(v).add(w,0,0),j%2==0?A:B,alpha,g);if(j%3==0)box(b,m,v,.025f,A,alpha/3);}
    ring(b,m,.48f,mid,t*3,4,0,B,(int)(alpha*pulse),g);
   }
   case 43 -> { // boot cage and progress ticks
    echo(b,m,0,0,h,A,(int)(alpha*env/2),g);
    for(int j=0;j<16;j++){double a=j*Math.PI/8;int c=j/16f<q?B:A;segment(b,m,polar(a,.48f,mid),polar(a,.57f,mid),c,alpha,g);}
    ring(b,m,.48f,mid,t*2,4,0,B,alpha,g);
   }
   case 44 -> { // discontinuous rift and alternate outline fragments
    for(int j=0;j<15;j++){double a=r.nextDouble()*Math.PI*2;Vector3f v=polar(a,rad+.12f,mid+(r.nextFloat()-.5f)*.85f);shard(b,m,v,a+t*4,.04f,.10f,j%2==0?A:B,alpha,g);}
    for(int j=-1;j<=1;j+=2)echo(b,m,j*.20f*env,j*.09f,h,j<0?A:B,(int)(alpha*env/4),g);
   }
   case 45 -> { // connected right-angle traces and luminous nodes
    for(int j=0;j<14;j++){double a=j*Math.PI*2/14;float y0=Math.max(.03f,mid-.42f),y1=Math.min(h,mid+.32f);Vector3f u=polar(a,.43f,y0),v=polar(a,.43f,mix(y0,y1,.5f)),w=polar(a+.24,.43f,v.y),z=polar(a+.24,.43f,y1);segment(b,m,u,v,A,alpha,g);segment(b,m,v,w,A,alpha,g);segment(b,m,w,z,B,alpha,g);box(b,m,z,.018f,B,alpha/2);}
   }
   case 46 -> { // animated large-to-small voxels
    for(int j=0;j<34;j++){double a=r.nextDouble()*Math.PI*2+t*3;float yy=mid+(r.nextFloat()-.5f)*.67f;float size=(.022f+.048f*r.nextFloat())*(1-.65f*release);box(b,m,polar(a,rad+r.nextFloat()*.18f,yy),size,j%2==0?A:B,alpha/2);}
   }
   case 47 -> { // triangulated wire cage with sweeping outline
    for(int j=0;j<12;j++){double a=j*Math.PI/6,bb=(j+1)*Math.PI/6;float lo=Math.max(0,mid-.40f),hi=Math.min(h+.1f,mid+.40f);Vector3f u=polar(a,.46f,lo),v=polar(bb,.46f,lo),w=polar(a+.26,.46f,hi);segment(b,m,u,v,A,alpha,g);segment(b,m,v,w,B,alpha,g);segment(b,m,w,u,A,alpha,g);}
    ring(b,m,.47f,mid,t,12,0,B,alpha,g);
   }
   case 48 -> { // stellar core, expanding spherical shock and ejecta
    float burst=smooth(.52f,.91f,t);Vector3f center=new Vector3f(0,h*.51f,0);
    sphere(b,m,center,.24f+burst*.95f,B,(int)(alpha*(1-burst)*.85f),g,40);
    for(int j=0;j<24;j++){double a=r.nextDouble()*Math.PI*2;float v=r.nextFloat()*2-1;float rr=.30f+burst*.85f;Vector3f start=polar(a,rr*(float)Math.sqrt(1-v*v),h*.51f+rr*v);Vector3f end=polar(a,(rr+.10f)*(float)Math.sqrt(1-v*v),h*.51f+(rr+.1f)*v);segment(b,m,start,end,j%3==0?B:A,alpha,g);}
   }
   case 49 -> { // flowing aurora curtains
    for(int j=0;j<6;j++){double a=j*Math.PI/3+t*2;arcPath(b,m,.46f+j*.025f,mid,a,4.9f,.85f,.10f,j%2==0?A:B,alpha*2/3,g,32,.027f);}
   }
   case 50 -> { // shrinking then opening spacetime tunnel
    for(int j=0;j<7;j++){float yy=h*(.12f+j*.13f);float rr=.24f+.43f*Math.abs(2*t-1)+.09f*(float)Math.sin(j*.7+t*6);ring(b,m,rr,yy,t*5+j*.35,36,.12f,j%2==0?A:B,alpha*(8-j)/8,g);}
   }
   case 51 -> { // traveling gravitational wave trains
    for(int j=0;j<6;j++){float age=(t*2+j/6f)%1f;float yy=dir==1?h*(1-age):dir==2?h*.5f+(j%2==0?1:-1)*age*h*.45f:h*age;ring(b,m,.40f+age*.40f,yy,t*2+j,40,.10f*(float)Math.sin(t*12+j),j%2==0?A:B,(int)(alpha*(1-age)),g);}
   }
   case 52 -> { // star dust with bounded geometry and little glints
    for(int j=0;j<88;j++){double a=r.nextDouble()*Math.PI*2+t*4;float yy=mid+(r.nextFloat()-.5f)*1.1f;Vector3f v=polar(a,rad+r.nextFloat()*.38f,yy);float size=.009f+r.nextFloat()*.025f;int c=j%3==0?B:A;segment(b,m,new Vector3f(v).add(-size,0,0),new Vector3f(v).add(size,0,0),c,alpha,g);if(j%3==0)segment(b,m,new Vector3f(v).add(0,-size,0),new Vector3f(v).add(0,size,0),B,alpha,g);}
   }
   case 53 -> { // dark matter tendrils, violet contour
    for(int j=0;j<8;j++)arcPath(b,m,rad,mid,t*3+j*.785,3.3f,.95f,.10f,j%3==0?B:A,alpha*2/3,g,24,.033f);
    ring(b,m,.43f,mid,t*2,40,.10f,B,alpha/2,g);
   }
   case 54 -> { // magical costume ribbons, no default lightning
    for(int j=0;j<5;j++){float yy=dir==2?h*.5f+(j%2==0?1:-1)*q*h*.43f:mid+(j-2)*.07f;arcPath(b,m,.36f+j*.025f,yy,t*8+j*1.26,5.1f,.32f,.04f,j%2==0?A:B,alpha,g,30,.013f);}
    for(int j=0;j<18;j++){double a=r.nextDouble()*Math.PI*2+t*4;Vector3f v=polar(a,.43f+r.nextFloat()*.12f,mid+(r.nextFloat()-.5f)*.5f);shard(b,m,v,a,.013f,.024f,B,alpha/2,g);}
   }
   case 55 -> { // fluttering butterfly silhouettes, paired hinged wings
    for(int j=0;j<14;j++){double a=j*Math.PI*2/14+t*3;float yy=mid+(float)Math.sin(j*1.8+t*7)*.30f;Vector3f v=polar(a,rad+.15f,yy);float flap=.025f+.065f*Math.abs((float)Math.sin(t*22+j));for(int sign=-1;sign<=1;sign+=2){Vector3f u=polar(a+sign*Math.PI/2,flap,0),tip=new Vector3f(v).add(u).add(0,.055f,.025f),low=new Vector3f(v).add(u).add(0,-.045f,.025f);quad(b,m,v,tip,new Vector3f(tip).add(0,-.035f,.018f),low,j%2==0?A:B,alpha/2);segment(b,m,v,tip,B,alpha,g);segment(b,m,v,low,A,alpha,g);}segment(b,m,new Vector3f(v).add(0,-.025f,0),new Vector3f(v).add(0,.03f,0),B,alpha,g);}
   }
   case 56,57 -> { // energy wings, feathers or horns
    boolean dark=s==57;float open=env*(.7f+.3f*(float)Math.sin(Math.PI*q));
    for(int side=-1;side<=1;side+=2)wing(b,m,h,open,side,dark,A,B,(int)(alpha*env),g);
    if(!dark)ring(b,m,.31f,h*1.06f,t*2,40,0,B,(int)(alpha*env),g);
    for(int j=0;j<4;j++)arcPath(b,m,.44f,mid,t*5+j*1.57,3.7f,.45f,.05f,j%2==0?A:B,alpha/2,g,20,.012f);
   }
   case 58 -> { // petals and final radial flower
    for(int j=0;j<24;j++){double a=j*Math.PI*2/24+t*4;Vector3f v=polar(a,rad+.08f,mid+(r.nextFloat()-.5f)*.55f);petal(b,m,v,a,.026f,.08f,j%3==0?B:A,alpha/2,g);}
    for(int j=0;j<8;j++){double a=j*Math.PI/4+t*2;petal(b,m,polar(a,.40f+pulse*.26f,mid),a,.08f,.18f,B,(int)(alpha*pulse),g);}
   }
   case 59 -> { // calligraphic ink strokes with branching capillaries
    for(int j=0;j<8;j++){double a=j*Math.PI/4+t*3;arcPath(b,m,.43f,mid,a,2.7f,.82f,.075f,A,alpha*2/3,g,26,.026f);Vector3f v=polar(a+1.4,.46f,mid);segment(b,m,v,polar(a+1.8,.56f,mid+.17f),B,alpha/2,g);}
   }
   case 60 -> { // rotating mosaic panels
    for(int j=0;j<28;j++){double a=j*Math.PI*2/14+t*.9;float yy=mid+(j<14?-.15f:.15f);Vector3f v=polar(a,rad,yy);float flip=.015f+.052f*Math.abs((float)Math.cos(t*9+j*.7));shard(b,m,v,a+t*5,flip,.06f,j%2==0?A:B,alpha,g);}
   }
   case 61 -> { // folding triangular origami sheets
    for(int j=0;j<18;j++){double a=j*Math.PI/9+t*2;Vector3f v=polar(a,rad,mid+(r.nextFloat()-.5f)*.6f);float fold=(float)Math.sin(t*8+j)*.07f;Vector3f u=new Vector3f(v).add(polar(a+.8,.08f,fold)),w=new Vector3f(v).add(0,.12f,0),z=new Vector3f(v).add(polar(a-.8,.08f,-fold));quad(b,m,v,u,w,w,A,alpha/3);quad(b,m,v,w,z,z,B,alpha/3);segment(b,m,v,w,B,alpha,g);segment(b,m,u,w,A,alpha,g);segment(b,m,w,z,B,alpha,g);}
   }
   case 62 -> { // iridescent bubble shells, expanding and disappearing
    for(int j=0;j<13;j++){float age=(t*1.8f+j/13f)%1f;double a=j*2.399+t*2;Vector3f v=polar(a,.43f+age*.35f,mid+(age-.5f)*.6f);int c=java.awt.Color.HSBtoRGB((j/13f+t*.3f)%1f,.45f,1f)&0xffffff;sphere(b,m,v,.035f+age*.09f,c,(int)(alpha*(1-age)/2),g,14);}
   }
   case 63 -> { // paint ribbons and coloured droplets
    for(int j=0;j<7;j++)arcPath(b,m,.45f+j*.018f,mid,t*4+j*.9,4.6f,.63f,.12f,j%2==0?A:B,alpha,g,24,.028f);
    for(int j=0;j<18;j++){double a=r.nextDouble()*Math.PI*2+t*3;box(b,m,polar(a,rad+r.nextFloat()*.18f,mid+(r.nextFloat()-.5f)*.55f),.015f+r.nextFloat()*.015f,j%2==0?A:B,alpha/3);}
   }
   case 64 -> { // articulated panels and toothed rings
    for(int j=0;j<16;j++){double a=j*Math.PI/8+t*2;Vector3f v=polar(a,rad,mid+(j%2==0?.15f:-.15f));shard(b,m,v,a,.05f,.085f,j%3==0?B:A,alpha,g);segment(b,m,polar(a,.47f,mid),polar(a,.56f,mid),B,alpha,g);}
    ring(b,m,.47f,mid,t*4,32,0,A,alpha,g);
   }
   case 65 -> { // converging alternate wireframe silhouettes
    for(int j=0;j<5;j++){double a=j*Math.PI*2/5+t*.7;float distance=(.17f+.50f*(1-q))*env;echo(b,m,(float)Math.cos(a)*distance,(float)Math.sin(a)*distance,h,j%2==0?A:B,(int)(alpha*env/4),g);}
    for(int j=0;j<3;j++)ring(b,m,.43f+pulse*.25f,mid+(j-1)*.14f,t*3+j,40,.09f,j%2==0?A:B,(int)(alpha*pulse),g);
   }
  }
  // Center direction gets a pair of opposed finishing sweeps; other styles use their own motifs.
  if(dir==2){float yy=q*h*.46f;ring(b,m,.43f,h*.5f+yy,t*2,24,0,B,alpha/4,g);ring(b,m,.43f,h*.5f-yy,-t*2,24,0,A,alpha/4,g);}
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
 private static void vert(VertexConsumer b,Matrix4f m,Vector3f v,int col,int alpha){TechPlatform.vertex(b,m,v.x,v.y,v.z,(col>>16)&255,(col>>8)&255,col&255,Math.min(255,Math.max(0,alpha)));}
}
