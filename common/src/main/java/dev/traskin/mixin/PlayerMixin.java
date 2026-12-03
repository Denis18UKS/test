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
 @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
 private void traskin$arcs(AbstractClientPlayer p,float yaw,float tick,PoseStack pose,MultiBufferSource source,int light,CallbackInfo ci){ClientSkins.arcs(p,pose,source);}
 @Unique private AbstractClientPlayer traskin$hand;
 @Inject(method="getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;",at=@At("RETURN"),cancellable=true)
 private void traskin$texture(AbstractClientPlayer p,CallbackInfoReturnable<ResourceLocation> ci){ci.setReturnValue(ClientSkins.texture(p,ci.getReturnValue()));}
 @Inject(method="renderHand",at=@At("HEAD"))
 private void traskin$start(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){traskin$hand=p;}
 @ModifyArg(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),index=0)
 private RenderType traskin$handType(RenderType original){if(traskin$hand!=null){RenderType type=ClientSkins.active(traskin$hand);if(type!=null)return type;}return original;}
 @Inject(method="renderHand",at=@At("RETURN"))
 private void traskin$end(PoseStack pose,MultiBufferSource source,int light,AbstractClientPlayer p,ModelPart arm,ModelPart sleeve,CallbackInfo ci){traskin$hand=null;}
}
