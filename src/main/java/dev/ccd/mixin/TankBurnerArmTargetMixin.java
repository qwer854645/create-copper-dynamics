package dev.ccd.mixin;

import dev.ccd.content.TankBlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reuse Create's deposit-only burner point and its native fuel insertion. */
@Mixin(com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes.BlazeBurnerType.class)
abstract class TankBurnerArmTargetMixin {
    @Inject(method="canCreatePoint",at=@At("RETURN"),cancellable=true)
    private void ccd$tankBurner(Level level,BlockPos pos,BlockState state,CallbackInfoReturnable<Boolean> cir){
        if(state.getBlock() instanceof TankBlazeBurnerBlock&&dev.ccd.CCDFeatures.enabled(state))cir.setReturnValue(true);
    }
}
