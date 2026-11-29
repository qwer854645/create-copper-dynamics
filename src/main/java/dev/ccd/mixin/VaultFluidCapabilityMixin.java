package dev.ccd.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(com.simibubi.create.content.fluids.FluidPropagator.class)
abstract class VaultFluidCapabilityMixin {
    @Inject(method="hasFluidCapability",at=@At("HEAD"),cancellable=true)
    private static void ccd$shell(net.minecraft.world.level.BlockGetter world,net.minecraft.core.BlockPos pos,net.minecraft.core.Direction face,CallbackInfoReturnable<Boolean> cir){
        if(world instanceof net.minecraft.world.level.Level level&&world.getBlockState(pos).getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock)
            cir.setReturnValue(level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,face)!=null);
    }
}
