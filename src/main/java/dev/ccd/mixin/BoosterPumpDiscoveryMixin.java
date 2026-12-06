package dev.ccd.mixin;

import com.simibubi.create.content.fluids.FluidPropagator;
import dev.ccd.CCDConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** A far pipe edit must still find a booster before its previously unpressurized section is connected. */
@Mixin(FluidPropagator.class)
abstract class BoosterPumpDiscoveryMixin {
    @WrapOperation(method = "propagateChangedPipe", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/fluids/FluidPropagator;getPumpRange()I"))
    private static int ccd$extendedPumpDiscovery(Operation<Integer> operation) {
        return Math.max(CCDConfig.boosterRange(operation.call()),
            dev.ccd.content.PortablePumpBaseBlockEntity.PIPE_RANGE);
    }
}
