package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import dev.ccd.logistics.PipetteTargetGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmAngleTarget.class)
abstract class PipetteTargetGeometryMixin {
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction;Z)V",
        at = @At(value = "CONSTANT", args = "doubleValue=0.5"))
    private double ccd$pipetteLength(double original) {
        return PipetteTargetGeometry.isSolving() ? 15 / 16d : original;
    }
}
