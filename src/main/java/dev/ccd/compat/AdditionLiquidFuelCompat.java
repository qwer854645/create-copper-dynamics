package dev.ccd.compat;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Read CCA's live liquid-burning recipes, including its cross-addon fluid tags. */
public final class AdditionLiquidFuelCompat {
    private AdditionLiquidFuelCompat(){}
    public static LiquidFuelCompat.Fuel find(Level level,FluidStack fluid){
        if(level==null||fluid.isEmpty()||!net.neoforged.fml.ModList.get().isLoaded("createaddition"))return null;
        // Preserve CCD's established full-bucket/native fuel semantics.
        if(fluid.getFluid().isSame(net.minecraft.world.level.material.Fluids.LAVA)
            ||fluid.getFluid().isSame(ProcessingMedia.ALL.getFirst().source.get()))return null;
        try{
            for(var holder:level.getRecipeManager().getRecipes()){
                var recipe=holder.value();
                if(!recipe.getClass().getName().equals("com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe"))continue;
                var type=recipe.getClass();
                var input=(net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient)type.getMethod("getFluidInput").invoke(recipe);
                if(!input.ingredient().test(fluid))continue;
                int amount=input.amount()/10;
                int ticks=(Integer)type.getMethod("getBurnTime").invoke(recipe)/10;
                boolean hot=(Boolean)type.getMethod("isSuperheated").invoke(recipe);
                return amount>0&&ticks>0?new LiquidFuelCompat.Fuel(amount,ticks,hot):null;
            }
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Unsupported CCA liquid-burning recipe API",error);}
        return null;
    }
}
