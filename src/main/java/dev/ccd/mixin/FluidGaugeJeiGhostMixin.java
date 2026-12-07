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
        boolean gauge=gui instanceof FactoryPanelSetItemScreen screen&&screen.getMenu().contentHolder instanceof FluidGaugeBehaviour;
        boolean requester=gui instanceof com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterScreen;
        if(!gauge&&!requester)return;
        var fluid = ingredient.getIngredient(NeoForgeTypes.FLUID_STACK).map(FluidStack::copy)
            .orElseGet(() -> ingredient.getIngredient(VanillaTypes.ITEM_STACK)
                .map(stack -> FluidStockItem.sample(stack, net.minecraft.client.Minecraft.getInstance().level)).orElse(FluidStack.EMPTY));
        if (fluid.isEmpty()) { if(gauge)cir.setReturnValue(List.of()); return; }
        var menu=(com.simibubi.create.foundation.gui.menu.GhostItemMenu<?>)gui.getMenu();
        var targets=new java.util.ArrayList<IGhostIngredientHandler.Target<I>>();
        for(int index=0;index<menu.ghostInventory.getSlots();index++){
        final int ghost=index;
        var slot = menu.getSlot(36+index);
        targets.add(new IGhostIngredientHandler.Target<I>() {
            @Override public net.minecraft.client.renderer.Rect2i getArea() {
                return new net.minecraft.client.renderer.Rect2i(gui.getGuiLeft()+slot.x,gui.getGuiTop()+slot.y,16,16);
            }
            @Override public void accept(I ignored) {
                var token = FluidStockItem.of(fluid);
                menu.ghostInventory.setStackInSlot(ghost,token);
                net.createmod.catnip.platform.CatnipServices.NETWORK.sendToServer(
                    new com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket(token,ghost));
            }
        });
        }
        cir.setReturnValue(targets);
    }
}
