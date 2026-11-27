package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSetItemScreen;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidGaugeBehaviour;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FactoryPanelSetItemScreen.class)
abstract class FluidGaugeSetItemPreviewMixin {
    @ModifyExpressionValue(method="renderBg", at=@At(value="INVOKE",
        target="Lcom/tterrag/registrate/util/entry/BlockEntry;asStack()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ccd$fluidPanel(ItemStack original) {
        return ((FactoryPanelSetItemScreen)(Object)this).getMenu().contentHolder instanceof FluidGaugeBehaviour
            ? new ItemStack(CopperDynamics.FLUID_GAUGE_ITEM.get()) : original;
    }
}
