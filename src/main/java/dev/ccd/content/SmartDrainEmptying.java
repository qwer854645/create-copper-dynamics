package dev.ccd.content;

import com.simibubi.create.content.fluids.potion.PotionFluidHandler;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public final class SmartDrainEmptying {
    private SmartDrainEmptying(){}
    public static Pair<FluidStack,ItemStack> empty(Level level,ItemStack stack,boolean simulate,SmartItemDrainBlockEntity drain){
        if(PotionFluidHandler.isPotionItem(stack)){
            var sample=PotionFluidHandler.getFluidFromPotionItem(stack);
            return drain.accepts(sample)?PotionFluidHandler.emptyPotion(stack,simulate):Pair.of(FluidStack.EMPTY,ItemStack.EMPTY);
        }
        var input=new SingleRecipeInput(stack.copyWithCount(1));
        var recipe=level.getRecipeManager().getAllRecipesFor(com.simibubi.create.AllRecipeTypes.EMPTYING.<SingleRecipeInput,EmptyingRecipe>getType()).stream()
            .filter(holder->holder.value().matches(input,level)&&drain.accepts(holder.value().getResultingFluid()))
            .sorted(java.util.Comparator.comparing(holder->holder.id().toString())).findFirst();
        if(recipe.isPresent()){
            var selected=recipe.get().value();
            if(simulate)return Pair.of(selected.getResultingFluid().copy(),ItemStack.EMPTY);
            var outputs=selected.rollResults(level.random);stack.shrink(1);
            return Pair.of(selected.getResultingFluid().copy(),outputs.isEmpty()?ItemStack.EMPTY:outputs.getFirst());
        }
        // Match native recipe precedence: do not fall back to draining an item with a rejected recipe.
        if(level.getRecipeManager().getAllRecipesFor(com.simibubi.create.AllRecipeTypes.EMPTYING.<SingleRecipeInput,EmptyingRecipe>getType()).stream().anyMatch(h->h.value().matches(input,level)))
            return Pair.of(FluidStack.EMPTY,ItemStack.EMPTY);
        var copy=stack.copyWithCount(1);var handler=copy.getCapability(Capabilities.FluidHandler.ITEM);
        if(handler==null)return Pair.of(FluidStack.EMPTY,ItemStack.EMPTY);
        var fluid=handler.drain(1000,IFluidHandler.FluidAction.SIMULATE);
        if(!drain.accepts(fluid))return Pair.of(FluidStack.EMPTY,ItemStack.EMPTY);
        if(!simulate){fluid=handler.drain(1000,IFluidHandler.FluidAction.EXECUTE);stack.shrink(1);}
        return Pair.of(fluid,handler.getContainer().copy());
    }
}
