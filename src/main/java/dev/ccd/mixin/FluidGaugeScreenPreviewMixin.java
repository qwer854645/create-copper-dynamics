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

@Mixin(FactoryPanelScreen.class)
abstract class FluidGaugeScreenPreviewMixin {
    @Shadow private FactoryPanelBehaviour behaviour;
    @ModifyExpressionValue(method="renderWindow", at=@At(value="INVOKE",
        target="Lcom/tterrag/registrate/util/entry/BlockEntry;asStack()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ccd$fluidPanel(ItemStack original) {
        return behaviour instanceof FluidGaugeBehaviour && com.simibubi.create.AllBlocks.FACTORY_GAUGE.isIn(original)
            ? new ItemStack(CopperDynamics.FLUID_GAUGE_ITEM.get()) : original;
    }
}
