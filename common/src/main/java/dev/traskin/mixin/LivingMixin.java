package dev.traskin.mixin;
import dev.traskin.ClientSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntityRenderer.class)
abstract class LivingMixin {
 @Inject(method="getRenderType",at=@At("RETURN"),cancellable=true)
 private void traskin$render(LivingEntity entity,boolean visible,boolean translucent,boolean outline,CallbackInfoReturnable<RenderType> ci){
  if(visible&&entity instanceof AbstractClientPlayer p){RenderType t=ClientSkins.active(p);if(t!=null)ci.setReturnValue(t);}
 }
}
