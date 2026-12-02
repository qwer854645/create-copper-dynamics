package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import dev.ccd.content.FluidAccessBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep the bridge's fixed socket outline independent of the inserted filter item. */
@Mixin(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer.class)
abstract class BridgeFilterOutlineMixin {
    @ModifyExpressionValue(method="tick",at=@At(value="INSTANCEOF",target="com/simibubi/create/content/logistics/filter/FilterItem"))
    private static boolean ccd$fixedSocket(boolean original,@Local FilteringBehaviour behaviour){
        return behaviour.blockEntity instanceof FluidAccessBlockEntity?false:original;
    }
}
