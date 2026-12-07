package dev.ccd.compat.emi;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.*;
import dev.emi.emi.api.recipe.*;
import dev.emi.emi.api.recipe.handler.*;
import dev.ccd.content.FluidStockItem;
import java.util.*;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** Requests network ingredients; never moves items from the player's inventory. */
public final class FluidStockRecipeHandler implements EmiRecipeHandler<StockKeeperRequestMenu> {
    @Override public EmiPlayerInventory getInventory(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<StockKeeperRequestMenu> screen){
        var stock=screen.getMenu().contentHolder.getLastClientsideStockSnapshotAsSummary();
        var entries=new ArrayList<dev.emi.emi.api.stack.EmiStack>();
        if(stock!=null)for(var entry:stock.getStacks()){
            var fluid=FluidStockItem.fluid(entry.stack);
            entries.add(fluid.isEmpty()?dev.emi.emi.api.stack.EmiStack.of(entry.stack).setAmount(entry.count)
                :dev.emi.emi.api.stack.EmiStack.of(fluid.getFluid(),fluid.getComponentsPatch(),entry.count));
        }
        return new EmiPlayerInventory(entries);
    }
    @Override public boolean supportsRecipe(EmiRecipe recipe){return recipe.getInputs().stream().anyMatch(i->i.getEmiStacks().stream().anyMatch(s->s.getKey() instanceof Fluid));}
    private List<List<BigItemStack>> inputs(EmiRecipe recipe){
        var groups=new ArrayList<List<BigItemStack>>();
        for(var ingredient:recipe.getInputs()){
            if(ingredient.isEmpty())continue;
            if(ingredient.getAmount()<=0||ingredient.getAmount()>Integer.MAX_VALUE)return List.of();
            var group=new ArrayList<BigItemStack>();
            for(var stack:ingredient.getEmiStacks()){
                var item=stack.getItemStack();
                if(stack.getKey() instanceof Fluid fluid)item=FluidStockItem.of(new FluidStack(fluid.builtInRegistryHolder(),1,stack.getComponentChanges()));
                if(!item.isEmpty())group.add(new BigItemStack(item.copyWithCount(1),(int)ingredient.getAmount()));
            }
            if(group.isEmpty())return List.of();
            groups.add(group);
        }
        return groups;
    }
    private boolean stage(EmiRecipe recipe,EmiCraftContext<StockKeeperRequestMenu> context,boolean execute){
        return context.getScreenHandler().getClass()==StockKeeperRequestMenu.class
            &&context.getScreen() instanceof StockKeeperRequestScreen screen
            &&dev.ccd.client.FluidRequestScreen.stage(screen,inputs(recipe),Math.max(1,context.getAmount()),execute);
    }
    @Override public boolean canCraft(EmiRecipe recipe,EmiCraftContext<StockKeeperRequestMenu> context){return stage(recipe,context,false);}
    @Override public boolean craft(EmiRecipe recipe,EmiCraftContext<StockKeeperRequestMenu> context){return stage(recipe,context,true);}
}
