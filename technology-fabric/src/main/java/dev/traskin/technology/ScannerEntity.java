package dev.traskin.technology;
import net.minecraft.core.BlockPos;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.block.state.BlockState;
final class ScannerEntity extends Station{
 ScannerEntity(BlockPos pos,BlockState state){super(pos,state);}
 @Override public void load(CompoundTag t){super.load(t);if(t.getBoolean("VisualOnly")){readVisual(t);return;}items.clear();ContainerHelper.loadAllItems(t,items);readPersistent(t);}
 @Override protected void saveAdditional(CompoundTag t){super.saveAdditional(t);ContainerHelper.saveAllItems(t,items);writePersistent(t);}
 @Override public CompoundTag getUpdateTag(){return visual();}
 @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
