package dev.ccd.logistics;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import java.util.function.Predicate;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.AllRecipeTypes;

/** Preview native recipe selection on copies, without rolling recipe outputs. */
public final class FillingOutputFilter {
    private FillingOutputFilter() {}
    public static boolean accepts(Level level,ItemStack item,FluidStack fluid,int required,Predicate<ItemStack> filter){
        if(required<=0||fluid.getAmount()<required)return false;
        var toFill=fluid.copyWithAmount(required);
        var input=new net.minecraft.world.item.crafting.SingleRecipeInput(item.copy());
        var assembly=com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.getRecipe(level,input,
            AllRecipeTypes.FILLING.getType(),FillingRecipe.class,
            holder->holder.value().matches(input,level)&&holder.value().getRequiredFluid().test(fluid))
            .filter(holder->holder.value().getRequiredFluid().test(toFill));
        if(assembly.isPresent())return assembly.get().value().getRollableResults().stream().anyMatch(o->o.getChance()>0&&filter.test(o.getStack()));
        net.minecraft.world.item.crafting.RecipeType<FillingRecipe> type=AllRecipeTypes.FILLING.getType();
        // FillingBySpout uses getRecipesFor's native result ordering, then tests
        // the amount actually being consumed, not the full available reservoir.
        var recipe=level.getRecipeManager().getRecipesFor(type,input,level).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value)
            .filter(r->r.getRequiredFluid().test(toFill)).findFirst();
        if(recipe.isPresent())return recipe.get().getRollableResults().stream().anyMatch(o->o.getChance()>0&&filter.test(o.getStack()));
        var result=com.simibubi.create.content.fluids.transfer.GenericItemFilling.fillItem(level,required,item.copy(),fluid.copy());
        return !result.isEmpty()&&filter.test(result);
    }
}
