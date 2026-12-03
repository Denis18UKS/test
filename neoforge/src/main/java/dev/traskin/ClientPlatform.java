package dev.traskin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
public final class ClientPlatform {
 public static ResourceLocation original(AbstractClientPlayer p){return p.getSkin().texture();}
 public static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.addVertex(m,x,y,z).setColor(r,g,blue,a);}
}
