package dev.ccd.compat;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Read CCA's live liquid-burning recipes, including its cross-addon fluid tags. */
public final class AdditionLiquidFuelCompat {
    private AdditionLiquidFuelCompat(){}
    private static boolean unavailable;
    public static LiquidFuelCompat.Fuel find(Level level,FluidStack fluid){
        if(unavailable||level==null||fluid.isEmpty()||!net.neoforged.fml.ModList.get().isLoaded("createaddition"))return null;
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
                int totalAmount=input.amount();
                int totalTicks=(Integer)type.getMethod("getBurnTime").invoke(recipe);
                if(totalAmount<=0||totalTicks<=0)continue;
                // Reduce the ratio exactly. Integer division by ten could make
                // small recipes unusable or change energy per mB.
                int divisor=gcd(totalAmount,totalTicks);
                int amount=totalAmount/divisor;
                int ticks=totalTicks/divisor;
                // Prefer CCA-sized batches when the ratio supports them.
                int batches=Math.max(1,100/amount);
                if((long)ticks*batches<=10000&&amount*batches<=4000){amount*=batches;ticks*=batches;}
                boolean hot=(Boolean)type.getMethod("isSuperheated").invoke(recipe);
                if(amount>4000||ticks>10000)continue;
                return new LiquidFuelCompat.Fuel(amount,ticks,hot);
            }
        }catch(ReflectiveOperationException|LinkageError error){
            unavailable=true;
            org.slf4j.LoggerFactory.getLogger("CCD-CCA-Fuel").error("Disabling CCA liquid-fuel adapter: unsupported recipe API",error);
        }
        return null;
    }
    private static int gcd(int a,int b){while(b!=0){int next=a%b;a=b;b=next;}return a;}
}
