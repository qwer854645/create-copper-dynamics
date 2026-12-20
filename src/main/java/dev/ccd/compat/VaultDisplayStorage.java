package dev.ccd.compat;

import dev.ccd.content.FluidSourceVaultBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Read-only inspection snapshot of the shared controller, including entity-less shell cells. */
public final class VaultDisplayStorage {
    private VaultDisplayStorage() {}
    public static IFluidHandler snapshot(Level level,BlockPos pos){
        var owner=FluidSourceVaultBlock.controller(level,pos);
        if(owner==null||!dev.ccd.CCDFeatures.enabled(owner.getBlockState()))return null;
        var fluid=owner.tank.getFluid().copy();int capacity=owner.tank.getCapacity();
        return new IFluidHandler(){
            public int getTanks(){return 1;}
            public FluidStack getFluidInTank(int slot){return slot==0?fluid.copy():FluidStack.EMPTY;}
            public int getTankCapacity(int slot){return slot==0?capacity:0;}
            public boolean isFluidValid(int slot,FluidStack stack){return false;}
            public int fill(FluidStack stack,FluidAction action){return 0;}
            public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
            public FluidStack drain(FluidStack stack,FluidAction action){return FluidStack.EMPTY;}
        };
    }
}
