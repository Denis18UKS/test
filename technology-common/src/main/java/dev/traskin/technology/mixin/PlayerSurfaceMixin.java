package dev.traskin.technology.mixin;
import dev.traskin.technology.SurfaceScan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=PlayerRenderer.class,priority=800)
abstract class PlayerSurfaceMixin{
 @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"))
 private void tech$begin(AbstractClientPlayer p,float yaw,float tick,PoseStack pose,MultiBufferSource source,int light,CallbackInfo ci){SurfaceScan.begin(p,pose,source,tick,false);}
 @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("RETURN"))
 private void tech$finish(AbstractClientPlayer p,float yaw,float tick,PoseStack pose,MultiBufferSource source,int light,CallbackInfo ci){SurfaceScan.finish();}
 @Inject(method="renderHand",at=@At("HEAD"))
 private void tech$handBegin(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){SurfaceScan.begin(p,pose,source,0,true);}
 @ModifyArg(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),index=0)
 private RenderType tech$hand(RenderType original){return SurfaceScan.body(original);}
 @Inject(method="renderHand",at=@At("RETURN"))
 private void tech$handFinish(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){SurfaceScan.finish();}
}
