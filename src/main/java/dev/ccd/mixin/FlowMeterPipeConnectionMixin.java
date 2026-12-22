package dev.ccd.mixin;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import dev.ccd.content.FlowMeterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unlike ordinary pipes, the meter cannot grow a new branch toward a neighbour. */
@Mixin(FluidPipeBlock.class)
abstract class FlowMeterPipeConnectionMixin {
    @Inject(method="canConnectTo",at=@At("HEAD"),cancellable=true)
    private static void ccd$fixedMeterPorts(BlockAndTintGetter world,BlockPos pos,BlockState state,
        Direction direction,CallbackInfoReturnable<Boolean> cir){
        if(state.getBlock() instanceof FlowMeterBlock)
            cir.setReturnValue(dev.ccd.CCDFeatures.enabled(state)
                &&FluidPropagator.getStraightPipeAxis(state)==direction.getAxis());
    }
}
