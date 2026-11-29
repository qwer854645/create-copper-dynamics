package dev.ccd.mixin;

import com.simibubi.create.content.fluids.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vault shells expose block capabilities without owning block entities. */
@Mixin(PipeConnection.class)
abstract class VaultPipeEndpointMixin {
    @Shadow Direction side;
    @Shadow java.util.Optional<FlowSource> source;
    @Inject(method="determineSource",at=@At("HEAD"),cancellable=true)
    private void ccd$vaultEndpoint(Level level,BlockPos pos,CallbackInfoReturnable<Boolean> cir){
        var target=pos.relative(side);
        if(!(level.getBlockState(target).getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock))return;
        var face=side.getOpposite();
        if(level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,target,face)==null)return;
        source=java.util.Optional.of(new FlowSource(new net.createmod.catnip.math.BlockFace(pos,side)){
            @Override public boolean isEndpoint(){return true;}
            @Override public com.simibubi.create.foundation.ICapabilityProvider<net.neoforged.neoforge.fluids.capability.IFluidHandler> provideHandler(){
                return com.simibubi.create.foundation.ICapabilityProvider.of(()->level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,target,face));
            }
        });
        cir.setReturnValue(true);
    }
}
