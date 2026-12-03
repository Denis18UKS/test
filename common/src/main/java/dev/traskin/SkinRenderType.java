package dev.traskin;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
public abstract class SkinRenderType extends RenderType {
 public static ShaderInstance shader;
 private SkinRenderType(){super("traskin",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
 public static RenderType make(ResourceLocation atlas){
  var texture=new TextureStateShard(atlas,false,false);
  var program=new ShaderStateShard(()->shader);
  return new RenderType("traskin_wave",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,
   ()->{program.setupRenderState();texture.setupRenderState();NO_TRANSPARENCY.setupRenderState();NO_CULL.setupRenderState();LIGHTMAP.setupRenderState();OVERLAY.setupRenderState();},
   ()->{OVERLAY.clearRenderState();LIGHTMAP.clearRenderState();NO_CULL.clearRenderState();NO_TRANSPARENCY.clearRenderState();texture.clearRenderState();program.clearRenderState();}){};
 }
}
