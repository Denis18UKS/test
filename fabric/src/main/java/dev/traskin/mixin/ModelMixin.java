package dev.traskin.mixin;
import dev.traskin.ClientSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractClientPlayer.class)
abstract class ModelMixin {
 @Inject(method="getModelName",at=@At("RETURN"),cancellable=true)
 private void traskin$model(CallbackInfoReturnable<String> ci){
  String m=ClientSkins.model(((AbstractClientPlayer)(Object)this).getUUID());if(!m.equals("keep"))ci.setReturnValue(m.equals("slim")?"slim":"default");
 }
}
