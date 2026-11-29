package dev.ccd.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(com.simibubi.create.content.fluids.pump.PumpBlockEntity.class)
abstract class VaultPumpEndpointMixin {
    @Inject(method="hasReachedValidEndpoint",at=@At("HEAD"),cancellable=true)
    private void ccd$vault(net.minecraft.world.level.LevelAccessor world,net.createmod.catnip.math.BlockFace face,boolean pull,CallbackInfoReturnable<Boolean> cir){
        var pos=face.getConnectedPos();
        if(world instanceof net.minecraft.world.level.Level level&&world.getBlockState(pos).getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock)
            cir.setReturnValue(level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,pos,face.getOppositeFace())!=null);
    }
}
