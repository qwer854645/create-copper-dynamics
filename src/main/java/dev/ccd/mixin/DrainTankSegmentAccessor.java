package dev.ccd.mixin;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(SmartFluidTankBehaviour.TankSegment.class)
public interface DrainTankSegmentAccessor {
    @Accessor("tank") SmartFluidTank ccd$tank();
}
