package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ccd.content.FluidStockItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Native Shift-click uses item stack size; fluid request counts are millibuckets. */
@Pseudo
@Mixin(targets={
    "com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen",
    "com.yision.phantom.content.logistics.tunablePortableTicker.TunablePortableTickerScreen"
},remap=false,priority=900)
abstract class FluidStockQuickTransferMixin {
    @WrapOperation(method="mouseClicked",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"),require=0)
    private int ccd$bucketBatch(ItemStack stack,Operation<Integer> original) {
        return stack.getItem() instanceof FluidStockItem ? 1000 : original.call(stack);
    }
}
