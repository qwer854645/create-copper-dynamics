package dev.ccd.content;

import java.util.List;
import java.util.function.Consumer;
import com.simibubi.create.content.fluids.tank.CreativeFluidTankBlockEntity.CreativeSmartFluidTank;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import dev.ccd.CopperDynamics;
import dev.ccd.CCDTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Reuse native creative draining and input disposal; only the fluid identity and capacity are fixed. */
public class CopperWaterBasinBlockEntity extends FluidTankBlockEntity implements dev.ccd.api.OpenFluidPort {
    @Override public net.minecraft.core.Direction openFluidFace(){return net.minecraft.core.Direction.UP;}
    @Override public net.neoforged.neoforge.fluids.capability.IFluidHandler openFluidHandler(){return getTankInventory();}
    public static final int CAPACITY = 1_000_000;

    public CopperWaterBasinBlockEntity(BlockPos pos, BlockState state) {
        this(CopperDynamics.COPPER_WATER_BASIN_BE.get(), pos, state);
    }
    protected CopperWaterBasinBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
    // Keep the regular native entity: FluidHelper deliberately duplicates containers for creative-tank entities.
    // Only the inventory needs creative behavior; survival buckets and bottles must still be consumed normally.
    @Override protected SmartFluidTank createInventory() { return new FixedSourceTank(Fluids.WATER, this::onFluidStackChanged, this::sourceAvailable); }
    protected final boolean sourceAvailable() {
        return level != null && !isRemoved() && level.hasChunkAt(worldPosition)
            && level.getBlockEntity(worldPosition) == this && dev.ccd.CCDFeatures.enabled(getBlockState());
    }
    // This container is always one block; skip native multiblock formation rather than creating zero-height tanks.
    @Override protected void updateConnectivity() { updateConnectivity = false; }
    @Override public int getMaxWidth() { return 1; }
    @Override public int getMaxLength(Direction.Axis axis, int width) { return 1; }
    @Override public void updateBoilerState() { boiler.clear(); }
    @Override public void toggleWindows() {} // An open basin always displays its water.

    @Override public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        CCDTooltip.infiniteContainer(tooltip, sneaking, getTankInventory());
        return true;
    }

    protected static final class FixedSourceTank extends CreativeSmartFluidTank {
        private final net.minecraft.world.level.material.Fluid source;
        private final java.util.function.BooleanSupplier available;
        protected FixedSourceTank(net.minecraft.world.level.material.Fluid source, Consumer<FluidStack> changed,
            java.util.function.BooleanSupplier available) {
            super(CAPACITY, changed);
            this.source = source;
            this.available = available;
            // The native entity calls createInventory from its constructor, before its other fields exist.
            fluid = sourceStack();
        }
        private FluidStack sourceStack() { return new FluidStack(source, CAPACITY); }

        @Override public FixedSourceTank setCapacity(int ignored) {
            super.setCapacity(CAPACITY);
            return this;
        }
        @Override public void setFluid(FluidStack ignored) { super.setFluid(sourceStack()); }
        // Native creative-tank bucket interaction sets the input fluid, or clears it after filling an item.
        @Override public void setContainedFluid(FluidStack ignored) { super.setContainedFluid(sourceStack()); }
        @Override public FixedSourceTank readFromNBT(HolderLookup.Provider registries, CompoundTag tag) {
            // The source is intrinsic to the block, rather than configurable saved cargo.
            fluid = sourceStack();
            return this;
        }
        @Override public int fill(FluidStack resource, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
            return available.getAsBoolean() ? super.fill(resource, action) : 0;
        }
        @Override public FluidStack drain(int amount, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
            return available.getAsBoolean() ? super.drain(amount, action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(FluidStack resource, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
            return available.getAsBoolean() ? super.drain(resource, action) : FluidStack.EMPTY;
        }
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
}
