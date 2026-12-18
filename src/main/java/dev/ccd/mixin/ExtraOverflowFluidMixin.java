package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.FluidStockItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extra Gauges 2.4: fluid stock remains a native logistics key, with one parcel's mB capacity. */
@Pseudo
@Mixin(targets="net.liukrast.eg.content.logistics.board.OverflowPanelBehaviour",remap=false)
abstract class ExtraOverflowFluidMixin {
    @ModifyVariable(method="setItem",at=@At("HEAD"),argsOnly=true)
    private ItemStack ccd$sampleFluid(ItemStack stack) {
        var panel=(FactoryPanelBehaviour)(Object)this;
        var fluid=FluidStockItem.sample(stack,panel.blockEntity.getLevel());
        return fluid.isEmpty()?stack:FluidStockItem.of(fluid);
    }
    @ModifyExpressionValue(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"))
    private int ccd$fluidCapacity(int original) {
        return ccd$isFluid()?FluidPackageItem.CAPACITY:original;
    }
    @ModifyConstant(method="tick",constant=@Constant(intValue=9))
    private int ccd$oneFluidParcel(int original) { return ccd$isFluid()?1:original; }
    @Inject(method={"getLowerLabel","getUpperLabel"},at=@At("RETURN"),cancellable=true)
    private void ccd$millibucketLabels(boolean shift, CallbackInfoReturnable<net.minecraft.network.chat.Component> cir) {
        if (ccd$isFluid()) cir.setReturnValue(cir.getReturnValue().copy().append(" (mB)"));
    }
    private boolean ccd$isFluid() {
        return !FluidStockItem.fluid(((FactoryPanelBehaviour)(Object)this).getFilter()).isEmpty();
    }
}
