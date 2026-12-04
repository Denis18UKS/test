package dev.traskin.effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
final class EffectPlatform {
 static void model(GuiGraphics g,int x,int y,int w,int h,int mx,int my,LivingEntity entity){
  int scale=Math.max(15,Math.min(w/3,(h-12)/2));
  InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+w/2,y+h-5,scale,x+w/2-mx,y+h/2-my,entity);
 }
 static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.vertex(m,x,y,z).color(r,g,blue,a).endVertex();}
}
