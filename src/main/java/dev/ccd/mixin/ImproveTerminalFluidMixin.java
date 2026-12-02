package dev.ccd.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The upstream mixins merge into these screens before injection preparation. */
@Pseudo
@Mixin(targets={
    "com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen",
    "de.theidler.create_mobile_packages.items.portable_stock_ticker.PortableStockTickerScreen",
    "com.yision.phantom.content.logistics.tunablePortableTicker.TunablePortableTickerScreen",
    "com.molox.createimp.compat.jei.CreateImpJeiPlugin"
},remap=false,priority=900)
abstract class ImproveTerminalFluidMixin {
    @org.spongepowered.asm.mixin.injection.Inject(method={"createimp$isFluidTemplateEntry","createimp$fluid"},at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$template(net.minecraft.world.item.ItemStack stack,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if(!net.neoforged.fml.ModList.get().isLoaded("createimp"))return;
        try {
            var type=Class.forName("com.molox.createimp.item.TemplateOrderTokenHelper");
            var target=type.getMethod("getTarget",net.minecraft.world.item.ItemStack.class).invoke(null,stack);
            if(target!=null) {
                var display=(net.minecraft.world.item.ItemStack)target.getClass().getMethod("display").invoke(target);
                if(display.getItem() instanceof dev.ccd.content.FluidStockItem)cir.setReturnValue(true);
            }
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Improve template display",error);}
    }
    @Redirect(method="*",at=@At(value="INVOKE",target="Lcom/molox/createimp/compat/fluidlogistics/FluidLogisticsCompat;isLoaded()Z"),require=0)
    private static boolean ccd$displayBridgeAvailable() { return true; }
}
