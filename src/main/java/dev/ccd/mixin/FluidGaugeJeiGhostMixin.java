package dev.ccd.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelSetItemScreen;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import dev.ccd.content.FluidGaugeBehaviour;
import dev.ccd.content.FluidStockItem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** Extend Create's existing handler so plugin registration order cannot replace this support. */
@Pseudo
@Mixin(targets="com.simibubi.create.compat.jei.GhostIngredientHandler", remap=false)
abstract class FluidGaugeJeiGhostMixin {
    @Inject(method="getTargetsTyped", at=@At("HEAD"), cancellable=true)
    private <I> void ccd$fluidSample(AbstractSimiContainerScreen<?> gui, ITypedIngredient<I> ingredient,
        boolean start, CallbackInfoReturnable<List<IGhostIngredientHandler.Target<I>>> cir) {
        if (!(gui instanceof FactoryPanelSetItemScreen screen)
            || !(screen.getMenu().contentHolder instanceof FluidGaugeBehaviour)) return;
        var fluid = ingredient.getIngredient(NeoForgeTypes.FLUID_STACK).map(FluidStack::copy)
            .orElseGet(() -> ingredient.getIngredient(VanillaTypes.ITEM_STACK)
                .map(stack -> FluidStockItem.sample(stack, net.minecraft.client.Minecraft.getInstance().level)).orElse(FluidStack.EMPTY));
        if (fluid.isEmpty()) { cir.setReturnValue(List.of()); return; }
        var slot = screen.getMenu().getSlot(36);
        cir.setReturnValue(List.of(new IGhostIngredientHandler.Target<I>() {
            @Override public net.minecraft.client.renderer.Rect2i getArea() {
                return new net.minecraft.client.renderer.Rect2i(screen.getGuiLeft()+slot.x,screen.getGuiTop()+slot.y,16,16);
            }
            @Override public void accept(I ignored) {
                var token = FluidStockItem.of(fluid);
                screen.getMenu().ghostInventory.setStackInSlot(0,token);
                net.createmod.catnip.platform.CatnipServices.NETWORK.sendToServer(
                    new com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket(token,0));
            }
        }));
    }
}
