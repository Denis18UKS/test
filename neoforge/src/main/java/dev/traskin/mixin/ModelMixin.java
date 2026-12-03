package dev.traskin.mixin;
import dev.traskin.ClientSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractClientPlayer.class)
abstract class ModelMixin {
 @Inject(method="getSkin",at=@At("RETURN"),cancellable=true)
 private void traskin$model(CallbackInfoReturnable<PlayerSkin> ci){
  String m=ClientSkins.model(((AbstractClientPlayer)(Object)this).getUUID());if(m.equals("keep"))return;
  PlayerSkin s=ci.getReturnValue();ci.setReturnValue(new PlayerSkin(s.texture(),s.textureUrl(),s.capeTexture(),s.elytraTexture(),m.equals("slim")?PlayerSkin.Model.SLIM:PlayerSkin.Model.WIDE,s.secure()));
 }
}
