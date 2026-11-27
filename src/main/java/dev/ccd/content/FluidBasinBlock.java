package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Native Basin placement, shape, wrench, comparator, hand interaction and output routing. */
public final class FluidBasinBlock extends BasinBlock {
    public static final MapCodec<FluidBasinBlock> CODEC = simpleCodec(FluidBasinBlock::new);
    public FluidBasinBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public BlockEntityType<? extends BasinBlockEntity> getBlockEntityType() {
        return CopperDynamics.FLUID_BASIN_BE.get();
    }
}
