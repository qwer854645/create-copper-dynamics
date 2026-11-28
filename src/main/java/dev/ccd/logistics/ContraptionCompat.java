package dev.ccd.logistics;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import dev.ccd.content.FluidSourceVaultBlock;

public final class ContraptionCompat {
    private ContraptionCompat() {}
    public static void setup(){
        BlockMovementChecks.registerAttachedCheck((state,level,pos,direction)->{
            if(!(state.getBlock() instanceof FluidSourceVaultBlock))return BlockMovementChecks.CheckResult.PASS;
            var next=pos.relative(direction);var other=level.getBlockState(next);
            return other.getBlock()==state.getBlock()&&FluidSourceVaultBlock.root(pos,state).equals(FluidSourceVaultBlock.root(next,other))
                ?BlockMovementChecks.CheckResult.SUCCESS:BlockMovementChecks.CheckResult.PASS;
        });
        var registry=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType.REGISTRY;
        registry.register(dev.ccd.CopperDynamics.SMART_FLUID_TANK.get(),dev.ccd.CopperDynamics.MOUNTED_SMART_TANK.get());
        registry.register(dev.ccd.CopperDynamics.HORIZONTAL_SMART_TANK.get(),dev.ccd.CopperDynamics.MOUNTED_SMART_TANK.get());
    }
}
