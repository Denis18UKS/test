package dev.traskin.technology;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import org.joml.Matrix4f;
import java.util.UUID;
final class StationRenderer implements BlockEntityRenderer<ScannerEntity>{
 StationRenderer(BlockEntityRendererProvider.Context ctx){}
 @Override public boolean shouldRenderOffScreen(ScannerEntity e){return e.active;}
 @Override public void render(ScannerEntity e,float delta,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  if(e.getLevel()==null)return;
  float t=e.active?Math.max(0,Math.min(1,(e.getLevel().getGameTime()+delta-e.start)/e.duration)):0;
  pose.pushPose();pose.translate(.5,.251,.5);
  VertexConsumer v=buffers.getBuffer(RenderType.lightning());Matrix4f m=pose.last().pose();int A=e.primary,B=e.secondary;
  float f=e.intensity/255f;
  ring(v,m,.43f,.005f,48,A,(int)((e.active?180:60)*f),.012f);
  if(e.active&&t<1){
   float height=1.8f;var player=e.subject==null?null:e.getLevel().getPlayerByUUID(e.subject);if(player!=null)height=player.getBbHeight();
   float sweep=e.equip()?Math.min(1,t/.27f):t;float y=sweep*height;
   if(!e.equip()||t<.27f){
    ring(v,m,.51f,y,48,A,(int)(200*f),.012f);quad(v,m,-.48f,y,-.48f,.48f,y,.48f,A,(int)(24*f));
    for(int i=0;i<9;i++){float x=-.44f+i*.11f;quad(v,m,x,y,-.44f,x+.004f,y+.003f,.44f,A,(int)(65*f));}
    effect(pose,buffers,e,14,sweep,height);
   }else if(t<.48f){effect(pose,buffers,e,28,(t-.27f)/.21f,height);effect(pose,buffers,e,43,(t-.27f)/.21f,height);}
   else if(t<.90f){effect(pose,buffers,e,64,(t-.48f)/.42f,height);effect(pose,buffers,e,28,(t-.48f)/.42f,height);}
   else{ring(v,m,.44f+(t-.90f)*2,height*(1-(t-.90f)*8),48,B,(int)(200*f*(1-t)*10),.018f);}
   for(int i=0;i<4;i++){double a=Math.PI/4+i*Math.PI/2;float x=(float)Math.cos(a)*.47f,z=(float)Math.sin(a)*.47f;quad(v,m,x-.006f,0,z,x+.006f,height,z+.006f,A,(int)(75*f));}
  }
  pose.popPose();
 }
 private void effect(PoseStack pose,MultiBufferSource buffers,Station e,int style,float t,float height){int[] p={style,e.primary,e.secondary,220,e.intensity,0,e.duration*50,0};ScanGeometry.draw(new Object[]{pose,buffers,Math.max(0,Math.min(1,t)),height,p,0,e.subject==null?new UUID(0,0):e.subject,e.duration*50});}
 private void ring(VertexConsumer v,Matrix4f m,float r,float y,int n,int c,int a,float w){for(int i=0;i<n;i++){double q=i*Math.PI*2/n,q2=(i+1)*Math.PI*2/n;vert(v,m,(float)Math.cos(q)*(r-w),y,(float)Math.sin(q)*(r-w),c,a);vert(v,m,(float)Math.cos(q2)*(r-w),y,(float)Math.sin(q2)*(r-w),c,a);vert(v,m,(float)Math.cos(q2)*(r+w),y,(float)Math.sin(q2)*(r+w),c,a);vert(v,m,(float)Math.cos(q)*(r+w),y,(float)Math.sin(q)*(r+w),c,a);}}
 private void quad(VertexConsumer v,Matrix4f m,float x,float y,float z,float x2,float y2,float z2,int c,int a){if(y==y2){vert(v,m,x,y,z,c,a);vert(v,m,x,y,z2,c,a);vert(v,m,x2,y,z2,c,a);vert(v,m,x2,y,z,c,a);}else{vert(v,m,x,y,z,c,a);vert(v,m,x2,y,z2,c,a);vert(v,m,x2,y2,z2,c,a);vert(v,m,x,y2,z,c,a);}}
 private void vert(VertexConsumer v,Matrix4f m,float x,float y,float z,int c,int a){TechPlatform.vertex(v,m,x,y,z,c>>16&255,c>>8&255,c&255,Math.max(0,Math.min(255,a)));}
}
