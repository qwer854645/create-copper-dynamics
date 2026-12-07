package dev.ccd.content;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Slot construction is adjusted by FluidBasinStorageMixin, preserving all native internal references. */
public final class FluidBasinBlockEntity extends BasinBlockEntity {
    public static final int ITEM_SLOTS = 9;
    public static final int FLUID_SLOTS = 4;
    public static final int SLOT_CAPACITY = 2_000;
    public static final int WORKING_CAPACITY = FLUID_SLOTS * SLOT_CAPACITY;
    public FluidBasinBlockEntity(BlockPos pos, BlockState state) {
        super(CopperDynamics.FLUID_BASIN_BE.get(), pos, state);
    }
    @Override protected void read(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries, boolean packet) {
        var upgraded = tag.copy();
        for (var key : java.util.List.of("InputItems", "OutputItems")) {
            if (upgraded.contains(key)) upgraded.getCompound(key).putInt("Size", ITEM_SLOTS);
        }
        super.read(upgraded, registries, packet);
    }
    private boolean available() {
        return level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)
            &&level.getBlockEntity(worldPosition)==this&&dev.ccd.CCDFeatures.enabled(getBlockState());
    }
    private final IFluidHandler externalFluids=new dev.ccd.logistics.LiveFluidPort(this,()->fluidCapability);
    private final IItemHandlerModifiable externalItems=new IItemHandlerModifiable(){
        @Override public int getSlots(){return available()?itemCapability.getSlots():0;}
        @Override public net.minecraft.world.item.ItemStack getStackInSlot(int slot){return available()?itemCapability.getStackInSlot(slot).copy():net.minecraft.world.item.ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return available()?itemCapability.getSlotLimit(slot):0;}
        @Override public boolean isItemValid(int slot,net.minecraft.world.item.ItemStack stack){return available()&&itemCapability.isItemValid(slot,stack);}
        @Override public net.minecraft.world.item.ItemStack insertItem(int slot,net.minecraft.world.item.ItemStack stack,boolean simulate){return available()?itemCapability.insertItem(slot,stack,simulate):stack;}
        @Override public net.minecraft.world.item.ItemStack extractItem(int slot,int amount,boolean simulate){return available()?itemCapability.extractItem(slot,amount,simulate):net.minecraft.world.item.ItemStack.EMPTY;}
        @Override public void setStackInSlot(int slot,net.minecraft.world.item.ItemStack stack){if(available())itemCapability.setStackInSlot(slot,stack);}
    };
    public IItemHandlerModifiable items() { return externalItems; }
    public IFluidHandler fluids() { return externalFluids; }
    @Override public void tick() {
        if (dev.ccd.CCDFeatures.enabled(getBlockState())) super.tick();
    }
}
