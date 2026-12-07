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
    private int ccd$fluidRange(int value,int min,int max,Operation<Integer> original,@Local ItemStack stack){
        return original.call(value,min,stack.getItem() instanceof FluidStockItem?100000:max);
    }
}
