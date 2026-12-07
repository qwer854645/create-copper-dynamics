package dev.ccd.mixin;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.*;
import dev.ccd.content.FluidStockItem;
import dev.ccd.compat.jei.CourierFluidTransfer;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.simibubi.create.compat.jei.StockKeeperTransferHandler",remap=false)
abstract class StockKeeperFluidRecipeMixin {
    @Inject(method="transferRecipeOnClient",at=@At("HEAD"),cancellable=true)
    private void ccd$fluidIngredients(StockKeeperRequestMenu menu,RecipeHolder<?> recipe,IRecipeSlotsView slots,
        Player player,boolean max,boolean execute,CallbackInfoReturnable<IRecipeTransferError> cir) {
        if(menu.getClass()!=StockKeeperRequestMenu.class||!(menu.screenReference instanceof StockKeeperRequestScreen screen))return;
        var inputs=slots.getSlotViews(RecipeIngredientRole.INPUT);
        if(inputs.stream().noneMatch(s->s.getDisplayedIngredient(NeoForgeTypes.FLUID_STACK).isPresent()))return;
        var groups=new java.util.ArrayList<java.util.List<BigItemStack>>();
        for(var slot:inputs){
            var candidates=new java.util.ArrayList<BigItemStack>();
            slot.getIngredients(NeoForgeTypes.FLUID_STACK).forEach(f->{if(!f.isEmpty())candidates.add(new BigItemStack(FluidStockItem.of(f),f.getAmount()));});
            if(candidates.isEmpty())slot.getIngredients(VanillaTypes.ITEM_STACK).forEach(s->{if(!s.isEmpty())candidates.add(new BigItemStack(s.copyWithCount(1),s.getCount()));});
            if(!candidates.isEmpty())groups.add(candidates);
        }
        cir.setReturnValue(dev.ccd.client.FluidRequestScreen.stage(screen,groups,max?1000:1,execute)?null:CourierFluidTransfer.error());
    }
}
