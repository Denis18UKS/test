package dev.traskin.technology.mixin;
import dev.traskin.technology.SurfaceScan;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(targets="net.neoforged.neoforge.items.ItemStackHandler",remap=false)
abstract class CosmeticHandlerMixin{
 @Inject(method="getStackInSlot",at=@At("HEAD"),cancellable=true,require=0,remap=false)
 private void tech$cosmeticView(int slot,CallbackInfoReturnable<ItemStack> ci){ItemStack st=SurfaceScan.overrideCosmetic(this,slot);if(st!=null)ci.setReturnValue(st);}
}
