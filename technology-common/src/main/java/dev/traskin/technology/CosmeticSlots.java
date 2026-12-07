package dev.traskin.technology;
import net.minecraft.world.item.ItemStack;
interface CosmeticSlots {
 ItemStack get(int slot);
 void set(int slot,ItemStack stack);
 boolean hidden(int slot);
 Object identity();
}
