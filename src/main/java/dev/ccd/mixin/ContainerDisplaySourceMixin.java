package dev.ccd.mixin;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** Container readings go through observers/stock switches, including with PnP. */
@Mixin(DisplaySource.class)
abstract class ContainerDisplaySourceMixin {
    @Inject(method="getAll",at=@At("RETURN"),cancellable=true)
    private static void ccd$containerSources(LevelAccessor level,BlockPos pos,CallbackInfoReturnable<List<DisplaySource>> cir){
        var block=level.getBlockState(pos).getBlock();
        if(block instanceof SmartFluidTankBlock || block instanceof FluidSourceVaultBlock
            || block instanceof FluidBasinBlock || block instanceof BufferPumpBlock
            || block instanceof FluidAtomizerBlock || block instanceof TankBlazeBurnerBlock
            || block instanceof CreativeDeliveryTankBlock || block instanceof FluidAccessBlock
            || block instanceof FluidHatchBlock)
            cir.setReturnValue(List.of());
    }
}
