package dev.traskin.technology;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import com.mojang.serialization.MapCodec;
final class ScannerBlock extends BaseEntityBlock{
 ScannerBlock(Properties p){super(p);}
 @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(ScannerBlock::new);}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ScannerEntity(p,s);}
 @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){return Block.box(0,0,0,16,4,16);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,TechPlatform.entityType(),Station::tick);}
 @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){if(!l.isClientSide&&player instanceof ServerPlayer sp&&l.getBlockEntity(p) instanceof Station e)e.interact(sp,player.isShiftKeyDown());return InteractionResult.sidedSuccess(l.isClientSide);}
 @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof Station e){e.active=false;Containers.dropContents(l,p,e);}super.onRemove(s,l,p,next,moving);}
}
