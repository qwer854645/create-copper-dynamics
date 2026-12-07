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
        if (!(stack.getItem() instanceof FluidStockItem)) return original.call(value,min,max);
        int index=ccd$menuIndex(stack);
        if(index<0)return original.call(value,min,100000);
        int current=amounts.get(index);
        int delta=value-current;
        return original.call(current+Integer.signum(delta)*(Math.abs(delta)>=10?1000:100),min,100000);
    }
    @org.spongepowered.asm.mixin.Shadow private java.util.List<Integer> amounts;
    private int ccd$menuIndex(ItemStack stack){
        var menu=((RedstoneRequesterScreen)(Object)this).getMenu();
        for(int i=0;i<menu.ghostInventory.getSlots();i++)if(menu.ghostInventory.getStackInSlot(i)==stack)return i;
        return -1;
    }
}
