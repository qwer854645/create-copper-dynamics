package dev.ccd.compat;

import dev.ccd.CCDFeatures;
import dev.ccd.content.FluidSourceVaultBlock;
import dev.ccd.content.FluidSourceVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Read-only stock-switch view, never exposed as a pipe capability. */
public final class VaultStockObservation {
    private VaultStockObservation() {}
    public static IFluidHandler at(Level level,BlockPos pos){
        if(level==null||!level.hasChunkAt(pos))return null;
        var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof FluidSourceVaultBlock)||!CCDFeatures.enabled(state))return null;
        var vault=FluidSourceVaultBlock.controller(level,pos);
        if(vault==null)return null;
        return new IFluidHandler(){
            public int getTanks(){return 1;}
            public int getTankCapacity(int tank){return tank==0?vault.tank.getCapacity():0;}
            public FluidStack getFluidInTank(int tank){
                if(tank!=0)return FluidStack.EMPTY;
                var fluid=vault.tank.getFluid().copy();
                if(!fluid.isEmpty()&&vault.isInfinite()&&FluidSourceVaultBlockEntity.eligible(fluid.getFluid()))
                    fluid.setAmount(vault.tank.getCapacity());
                return fluid;
            }
            public boolean isFluidValid(int tank,FluidStack fluid){return false;}
            public int fill(FluidStack fluid,FluidAction action){return 0;}
            public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
            public FluidStack drain(FluidStack fluid,FluidAction action){return FluidStack.EMPTY;}
        };
    }
}
