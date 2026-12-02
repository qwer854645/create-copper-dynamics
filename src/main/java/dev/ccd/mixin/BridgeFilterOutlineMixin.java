package dev.ccd.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import dev.ccd.content.FluidAccessBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keep the bridge's fixed socket outline independent of the inserted filter item. */
@Mixin(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer.class)
abstract class BridgeFilterOutlineMixin {
    @ModifyVariable(method="tick",at=@At("STORE"),ordinal=0)
    private static boolean ccd$fixedSocket(boolean original,@Local FilteringBehaviour behaviour){
        return behaviour.blockEntity instanceof FluidAccessBlockEntity?false:original;
    }
}
