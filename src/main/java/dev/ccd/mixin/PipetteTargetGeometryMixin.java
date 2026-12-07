package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import dev.ccd.logistics.PipetteTargetGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmAngleTarget.class)
abstract class PipetteTargetGeometryMixin {
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    private net.minecraft.world.phys.Vec3 ccd$pipetteWrist(net.minecraft.world.phys.Vec3 original) {
        return PipetteTargetGeometry.wristOffset(original);
    }
}
