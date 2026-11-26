package dev.ccd.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.ccd.content.FluidStockItem;

/** CCD delivers directly into warehouse storage rather than Improve's packager cache. */
@Pseudo
@Mixin(targets="com.molox.createimp.block.work_warehouse.WorkWarehouseBlockEntity",remap=false)
abstract class ImproveWarehouseSettlementMixin {
    @Shadow private void settleFromOwnStorage() { throw new AssertionError(); }
    @Inject(method="reconcileDemandList",at=@At("HEAD"),require=0)
    private void ccd$settleStoredFluid(CallbackInfo ci) {
        var demands=(java.util.List<?>)dev.ccd.compat.ImproveFluidCompat.call(this,"getDemandList",new Class<?>[]{});
        for(var demand:demands) {
            var item=(net.minecraft.world.item.ItemStack)dev.ccd.compat.ImproveFluidCompat.call(demand,"item",new Class<?>[]{});
            if(item.getItem() instanceof FluidStockItem){settleFromOwnStorage();return;}
        }
    }
}
