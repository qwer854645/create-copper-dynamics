package dev.ccd.mixin;

import dev.ccd.content.SmartTankClusterInventory;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Virtual fluid slots share one capacity; the native switch must count it once. */
@Mixin(com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity.class)
abstract class SmartTankThresholdMixin {
    @WrapOperation(method="updateCurrentLevel",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;getTankCapacity(I)I"))
    private int ccd$sharedCapacity(IFluidHandler handler,int tank,Operation<Integer> operation){
        // Native skips slots of zero capacity, so retain occupied-slot amounts
        // and assign all remaining shared room to the first virtual slot.
        if(handler instanceof SmartTankClusterInventory smart){
            long stored=handler.getFluidInTank(tank).getAmount();
            long room=tank==0?Math.max(0,(long)smart.capacity()-smart.amount()):0;
            return (int)Math.min(Integer.MAX_VALUE,stored+room);
        }
        return operation.call(handler,tank);
    }
}
