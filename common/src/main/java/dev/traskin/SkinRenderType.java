package dev.traskin;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
public abstract class SkinRenderType extends RenderType {
 public static ShaderInstance shader;
 private SkinRenderType(){super("traskin",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
 public static RenderType make(ResourceLocation atlas,float[] plane,boolean extension){
  var texture=new TextureStateShard(atlas,false,false);
  java.util.function.Supplier<ShaderInstance> chosen=()->extension&&ClientEffects.shader()!=null?ClientEffects.shader():shader;
  var program=new ShaderStateShard(chosen);
  return new RenderType("traskin_wave",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,
   ()->{program.setupRenderState();ShaderInstance active=chosen.get();if(active!=null){var u=active.getUniform("WavePlane");if(u!=null)u.set(plane[0],plane[1],plane[2],plane[3]);}
    texture.setupRenderState();NO_TRANSPARENCY.setupRenderState();LEQUAL_DEPTH_TEST.setupRenderState();COLOR_DEPTH_WRITE.setupRenderState();NO_CULL.setupRenderState();LIGHTMAP.setupRenderState();OVERLAY.setupRenderState();},
   ()->{OVERLAY.clearRenderState();LIGHTMAP.clearRenderState();NO_CULL.clearRenderState();COLOR_DEPTH_WRITE.clearRenderState();LEQUAL_DEPTH_TEST.clearRenderState();NO_TRANSPARENCY.clearRenderState();texture.clearRenderState();program.clearRenderState();}){};
 }
}
