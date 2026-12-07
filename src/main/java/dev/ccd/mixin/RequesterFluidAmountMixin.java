package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterScreen;
import dev.ccd.content.FluidStockItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RedstoneRequesterScreen.class)
abstract class RequesterFluidAmountMixin {
    @WrapOperation(method="mouseScrolled",at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;clamp(III)I"))
    private int ccd$fluidRange(int value,int min,int max,Operation<Integer> original,@Local ItemStack stack,
        @Local(ordinal=2) int slotIndex){
        if (!(stack.getItem() instanceof FluidStockItem)) return original.call(value,min,max);
        int current=amounts.get(slotIndex);
        int delta=value-current;
        return dev.ccd.logistics.FluidAmountSteps.scroll(current, Integer.signum(delta),
            net.minecraft.client.gui.screens.Screen.hasShiftDown(), net.minecraft.client.gui.screens.Screen.hasControlDown(), min, 100000);
    }
    @org.spongepowered.asm.mixin.Shadow private java.util.List<Integer> amounts;
}
