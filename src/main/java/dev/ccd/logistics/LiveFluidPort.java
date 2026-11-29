package dev.ccd.logistics;

import java.util.function.Supplier;
import dev.ccd.CCDFeatures;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** External capability view; internal storage remains usable for saving and ownership transfers. */
public final class LiveFluidPort implements IFluidHandler {
    private final BlockEntity owner;
    private final Supplier<IFluidHandler> storage;
    public LiveFluidPort(BlockEntity owner, Supplier<IFluidHandler> storage) {
        this.owner=owner;this.storage=storage;
    }
    private boolean available(){
        var level=owner.getLevel();
        return level!=null&&!owner.isRemoved()&&level.hasChunkAt(owner.getBlockPos())
            &&level.getBlockEntity(owner.getBlockPos())==owner&&CCDFeatures.enabled(owner.getBlockState());
    }
    @Override public int getTanks(){return available()?storage.get().getTanks():0;}
    @Override public FluidStack getFluidInTank(int slot){return available()?storage.get().getFluidInTank(slot).copy():FluidStack.EMPTY;}
    @Override public int getTankCapacity(int slot){return available()?storage.get().getTankCapacity(slot):0;}
    @Override public boolean isFluidValid(int slot,FluidStack fluid){return available()&&storage.get().isFluidValid(slot,fluid);}
    @Override public int fill(FluidStack fluid,FluidAction action){return available()?storage.get().fill(fluid,action):0;}
    @Override public FluidStack drain(int amount,FluidAction action){return available()?storage.get().drain(amount,action):FluidStack.EMPTY;}
    @Override public FluidStack drain(FluidStack fluid,FluidAction action){return available()?storage.get().drain(fluid,action):FluidStack.EMPTY;}
}
