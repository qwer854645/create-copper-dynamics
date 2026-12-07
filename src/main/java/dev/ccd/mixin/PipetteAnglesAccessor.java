package dev.ccd.mixin;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ArmAngleTarget.class)
public interface PipetteAnglesAccessor {
    @Accessor("baseAngle") float ccd$base();
    @Accessor("lowerArmAngle") float ccd$lower();
    @Accessor("upperArmAngle") float ccd$upper();
    @Accessor("headAngle") void ccd$head(float angle);
}
