package dev.ccd.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(com.simibubi.create.content.fluids.FluidPropagator.class)
abstract class VaultFluidCapabilityMixin {
    @Inject(method="hasFluidCapability",at=@At("HEAD"),cancellable=true)
    private static void ccd$shell(net.minecraft.world.level.BlockGetter world,net.minecraft.core.BlockPos pos,net.minecraft.core.Direction face,CallbackInfoReturnable<Boolean> cir){
        var state=world.getBlockState(pos);
        if(!(state.getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock))return;
        if(world instanceof net.minecraft.world.level.Level level)
            cir.setReturnValue(level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,face)!=null);
        else
            // Chunk render regions are BlockGetters, not Levels. Shell cells have no
            // block entity, so Create's default capability probe misses their drain connector.
            cir.setReturnValue(dev.ccd.CCDFeatures.enabled(state)
                &&dev.ccd.content.FluidSourceVaultBlock.isFluidPort(pos,state,face));
    }
}
