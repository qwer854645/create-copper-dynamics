package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import dev.ccd.content.FluidStockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep native scrolling and packets; only fluid entries use millibucket bounds. */
@Mixin(FactoryPanelScreen.class)
abstract class FluidPanelAmountMixin {
    @WrapOperation(method="mouseScrolled",at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;clamp(III)I"))
    private int ccd$millibucketRange(int value,int min,int max,Operation<Integer> original,@Local BigItemStack entry) {
        if (!(entry.stack.getItem() instanceof FluidStockItem)) return original.call(value,min,max);
        int delta=value-entry.count;
        return dev.ccd.logistics.FluidAmountSteps.scroll(entry.count, Integer.signum(delta),
            net.minecraft.client.gui.screens.Screen.hasShiftDown(), net.minecraft.client.gui.screens.Screen.hasControlDown(), min, 100000);
    }
}
