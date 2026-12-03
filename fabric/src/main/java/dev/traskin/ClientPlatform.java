package dev.traskin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
public final class ClientPlatform {
 public static ResourceLocation original(AbstractClientPlayer p){return p.getSkinTextureLocation();}
 public static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.vertex(m,x,y,z).color(r,g,blue,a).endVertex();}
}
