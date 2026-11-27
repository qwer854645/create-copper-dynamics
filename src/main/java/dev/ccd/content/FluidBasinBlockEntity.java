package dev.ccd.content;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Slot construction is adjusted by FluidBasinStorageMixin, preserving all native internal references. */
public final class FluidBasinBlockEntity extends BasinBlockEntity {
    public static final int ITEM_SLOTS = 3;
    public static final int FLUID_SLOTS = 3;
    public static final int SLOT_CAPACITY = 2_000;
    public static final int WORKING_CAPACITY = FLUID_SLOTS * SLOT_CAPACITY;
    public FluidBasinBlockEntity(BlockPos pos, BlockState state) {
        super(CopperDynamics.FLUID_BASIN_BE.get(), pos, state);
    }
    public IItemHandlerModifiable items() { return itemCapability; }
    public IFluidHandler fluids() { return fluidCapability; }
    @Override public void tick() {
        if (dev.ccd.CCDFeatures.enabled(getBlockState())) super.tick();
    }
}
