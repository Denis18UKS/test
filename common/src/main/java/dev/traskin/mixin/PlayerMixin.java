package dev.traskin.mixin;
import dev.traskin.ClientSkins;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(PlayerRenderer.class)
abstract class PlayerMixin {
 @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"))
 private void traskin$bodyStart(AbstractClientPlayer p,float yaw,float tick,PoseStack pose,MultiBufferSource source,int light,CallbackInfo ci){ClientSkins.begin(p,pose,false);}
 @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
 private void traskin$arcs(AbstractClientPlayer p,float yaw,float tick,PoseStack pose,MultiBufferSource source,int light,CallbackInfo ci){ClientSkins.finish(p,source,false);ClientSkins.arcs(p,pose,source);}
 @Unique private AbstractClientPlayer traskin$hand;
 @Unique private int traskin$handLayer;
 @Inject(method="getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;",at=@At("RETURN"),cancellable=true)
 private void traskin$texture(AbstractClientPlayer p,CallbackInfoReturnable<ResourceLocation> ci){ci.setReturnValue(ClientSkins.texture(p,ci.getReturnValue()));}
 @Inject(method="renderHand",at=@At("HEAD"))
 private void traskin$start(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){traskin$hand=p;traskin$handLayer=0;ClientSkins.begin(p,pose,true);}
 @ModifyArg(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),index=0)
 private RenderType traskin$handType(RenderType original){if(traskin$hand==null)return original;
  // Vanilla emits the base arm first and the transparent sleeve second.
  return ClientSkins.handRenderType(traskin$hand,original,traskin$handLayer++>0);}
 @Inject(method="renderHand",at=@At("RETURN"))
 private void traskin$end(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){ClientSkins.finish(p,source,true);traskin$hand=null;traskin$handLayer=0;}
}
