package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
final class EffectPlatform {
 static void model(GuiGraphics g,int x,int y,int w,int h,int mx,int my,LivingEntity entity){
  int scale=Math.max(15,Math.min(w/3,(h-12)/2));
  InventoryScreen.renderEntityInInventoryFollowsMouse(g,x,y,x+w,y+h,scale,0f,mx,my,entity);
 }
 static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.addVertex(m,x,y,z).setColor(r,g,blue,a);}
}
