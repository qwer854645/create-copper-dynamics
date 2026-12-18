package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class SprinklerBlock extends Block implements IBE<SprinklerBlockEntity>, IWrenchable {
    public static final MapCodec<SprinklerBlock> CODEC = simpleCodec(SprinklerBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(1,10.25,1,15,12,15),box(3,12,3,13,14,13),box(3,14,3,13,16,13));
    public SprinklerBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }
    @Override public Class<SprinklerBlockEntity> getBlockEntityClass() { return SprinklerBlockEntity.class; }
    @Override public BlockEntityType<? extends SprinklerBlockEntity> getBlockEntityType() { return CopperDynamics.SPRINKLER_BE.get(); }
    @Override public void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) IBE.onRemove(state,level,pos,next);
        super.onRemove(state,level,pos,next,moving);
    }
}
