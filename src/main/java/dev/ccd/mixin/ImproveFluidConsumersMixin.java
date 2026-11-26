package dev.ccd.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Enable only audited consumers of the adapted display API, never the global mod-presence check. */
@Pseudo
@Mixin(targets={
    "com.molox.createimp.block.template_panel.TemplateMaterialCalculator$ItemOnlyKey",
    "com.molox.createimp.block.template_panel.TemplateMaterialCalculator$StockKey",
    "com.molox.createimp.block.template_panel.TemplatePanelBehaviour",
    "com.molox.createimp.block.work_warehouse.WorkWarehouseBlockEntity",
    "com.molox.createimp.block.work_warehouse.WorkWarehouseTemplateSnapshot$LogArg",
    "com.molox.createimp.item.TemplateOrderTokenHelper",
    "com.molox.createimp.compat.MobilePackagesRequestContext",
    "com.molox.createimp.screen.ProcessManagerScreen",
    "com.molox.createimp.screen.TemplateMaterialsScreen",
    "com.molox.createimp.screen.TemplatePanelScreen"
},remap=false)
abstract class ImproveFluidConsumersMixin {
    @Redirect(method="*",at=@At(value="INVOKE",target="Lcom/molox/createimp/compat/fluidlogistics/FluidLogisticsCompat;isLoaded()Z"),require=0)
    private static boolean ccd$fluidDisplayAvailable() { return true; }
}
