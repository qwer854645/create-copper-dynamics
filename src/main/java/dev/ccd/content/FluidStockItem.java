package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;

/** Identity adapter for Create's ItemStack-based logistics: one count means one mB.
 * Never inserted into physical inventories by CCD; actual cargo is a FluidPackageItem. */
public final class FluidStockItem extends Item {
    public FluidStockItem(Properties properties) { super(properties.stacksTo(1)); }
    public static ItemStack of(FluidStack fluid) {
        if (fluid.isEmpty()) return ItemStack.EMPTY;
        ItemStack token = new ItemStack(CopperDynamics.FLUID_STOCK.get());
        token.set(CopperDynamics.FLUID_CARGO.get(), new FluidCargo(fluid.copyWithAmount(1)));
        return token;
    }
    public static FluidStack fluid(ItemStack stack) {
        if (!(stack.getItem() instanceof FluidStockItem)) return FluidStack.EMPTY;
        FluidCargo cargo = stack.get(CopperDynamics.FLUID_CARGO.get());
        return cargo == null ? FluidStack.EMPTY : cargo.fluid();
    }
    public static FluidStack sample(ItemStack stack) {
        if (stack.isEmpty()) return FluidStack.EMPTY;
        if (com.simibubi.create.content.fluids.potion.PotionFluidHandler.isPotionItem(stack))
            return com.simibubi.create.content.fluids.potion.PotionFluidHandler.getFluidFromPotionItem(stack).copyWithAmount(1);
        FluidStack token = fluid(stack);
        if (!token.isEmpty()) return token;
        FluidStack cargo = FluidPackageItem.contents(stack);
        if (!cargo.isEmpty()) return cargo.copyWithAmount(1);
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        if (handler != null) for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack content = handler.getFluidInTank(i);
            if (!content.isEmpty()) return content.copyWithAmount(1);
        }
        return FluidStack.EMPTY;
    }
    /** Read a sample without emptying the container or rolling recipe byproducts. */
    public static FluidStack sample(ItemStack stack, net.minecraft.world.level.Level level) {
        var fluid = sample(stack);
        if (!fluid.isEmpty() || stack.isEmpty() || level == null) return fluid;
        var associated = dev.ccd.compat.DeployerFluidAssociations.sample(level, stack);
        if (!associated.isEmpty()) return associated;
        return com.simibubi.create.AllRecipeTypes.EMPTYING
            .<net.minecraft.world.item.crafting.SingleRecipeInput, com.simibubi.create.content.fluids.transfer.EmptyingRecipe>find(
                new net.minecraft.world.item.crafting.SingleRecipeInput(stack.copyWithCount(1)), level)
            .map(recipe -> recipe.value().getResultingFluid().copyWithAmount(1))
            .orElse(FluidStack.EMPTY);
    }
    @Override public Component getName(ItemStack stack) {
        FluidStack fluid = fluid(stack);
        return fluid.isEmpty() ? Component.translatable("item.ccd.fluid_stock")
            : dev.ccd.compat.FluidNames.name(fluid);
    }
}
