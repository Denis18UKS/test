package dev.traskin.technology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.block.state.BlockState;
final class ScannerEntity extends Station{
 ScannerEntity(BlockPos pos,BlockState state){super(pos,state);}
 @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider r){super.loadAdditional(t,r);if(t.getBoolean("VisualOnly")){readVisual(t);renderGear.clear();ContainerHelper.loadAllItems(t.getCompound("ScanGear"),renderGear,r);return;}items.clear();ContainerHelper.loadAllItems(t,items,r);readPersistent(t);}
 @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider r){super.saveAdditional(t,r);ContainerHelper.saveAllItems(t,items,r);writePersistent(t);}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){CompoundTag t=visual();if(active&&equip()){CompoundTag gear=new CompoundTag();ContainerHelper.saveAllItems(gear,renderGear,r);t.put("ScanGear",gear);}return t;}
 @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
