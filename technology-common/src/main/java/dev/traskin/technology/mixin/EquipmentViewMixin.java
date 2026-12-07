package dev.traskin.technology.mixin;
import dev.traskin.technology.SurfaceScan;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Player.class)
abstract class EquipmentViewMixin{
 @Inject(method="getItemBySlot",at=@At("HEAD"),cancellable=true)
 private void tech$visualSlot(EquipmentSlot slot,CallbackInfoReturnable<ItemStack> ci){ItemStack visual=SurfaceScan.override((Player)(Object)this,slot);if(visual!=null)ci.setReturnValue(visual);}
}
