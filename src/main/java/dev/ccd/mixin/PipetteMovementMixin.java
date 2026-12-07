package dev.ccd.mixin;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import dev.ccd.content.FluidArmBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pause movement only: kinetic ticks, behaviours and synchronization remain live. */
@Mixin(ArmBlockEntity.class)
abstract class PipetteMovementMixin {
    @Inject(method="tickMovementProgress",at=@At("HEAD"),cancellable=true)
    private void ccd$dwell(CallbackInfoReturnable<Boolean> cir){
        if((Object)this instanceof FluidArmBlockEntity arm&&arm.transferPaused()) {
            if(arm.getLevel()!=null&&arm.getLevel().isClientSide())arm.settleTransferPose();
            cir.setReturnValue(false);
        }
    }
}
