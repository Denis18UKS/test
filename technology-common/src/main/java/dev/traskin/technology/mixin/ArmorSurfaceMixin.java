package dev.traskin.technology.mixin;
import dev.traskin.technology.SurfaceScan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HumanoidArmorLayer.class)
abstract class ArmorSurfaceMixin{
 @SuppressWarnings({"rawtypes","unchecked"})
 @Inject(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",at=@At("HEAD"),cancellable=true)
 private void tech$reveal(PoseStack pose,MultiBufferSource source,int light,LivingEntity entity,float a,float b,float tick,float age,float yaw,float pitch,CallbackInfo ci){
  if(!SurfaceScan.armorActive(entity,source))return;
  SurfaceScan.renderArmor(entity,wrapped->((HumanoidArmorLayer)(Object)this).render(pose,wrapped,light,entity,a,b,tick,age,yaw,pitch));
  ci.cancel();
 }
}
