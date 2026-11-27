package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidGaugeBehaviour;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FactoryPanelScreen.class)
abstract class FluidGaugeScreenPreviewMixin {
    @Shadow private FactoryPanelBehaviour behaviour;
    @ModifyExpressionValue(method="renderWindow", at=@At(value="INVOKE",
        target="Lcom/tterrag/registrate/util/entry/BlockEntry;asStack()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ccd$fluidPanel(ItemStack original) {
        if (!(behaviour instanceof FluidGaugeBehaviour) || !com.simibubi.create.AllBlocks.FACTORY_GAUGE.isIn(original))
            return original;
        var preview = new ItemStack(CopperDynamics.FLUID_GAUGE_ITEM.get());
        var fluid = dev.ccd.content.FluidStockItem.fluid(behaviour.getFilter());
        if (!fluid.isEmpty()) preview.set(CopperDynamics.FLUID_CARGO.get(), new dev.ccd.content.FluidCargo(fluid));
        return preview;
    }
    // Only the large preview overlay is removed; input/output slots still show their fluid samples.
    @ModifyArg(method="renderWindow", at=@At(value="INVOKE",
        target="Lnet/createmod/catnip/gui/element/GuiGameElement;of(Lnet/minecraft/world/item/ItemStack;)Lnet/createmod/catnip/gui/element/GuiGameElement$GuiRenderBuilder;"), index=0)
    private ItemStack ccd$hideFloatingSample(ItemStack original) {
        return behaviour instanceof FluidGaugeBehaviour && original.getItem() instanceof dev.ccd.content.FluidStockItem
            ? ItemStack.EMPTY : original;
    }
}
