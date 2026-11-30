package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PonderBasinRecipeTests {
    @GameTest(template="empty") public static void ponderTeaExampleUsesNativeRecipe(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos.below(),com.simibubi.create.AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
            com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
            com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
        h.setBlock(pos,CopperDynamics.FLUID_BASIN.get());
        var basin=(FluidBasinBlockEntity)h.getBlockEntity(pos);
        basin.inputTank.getCapability().fill(new FluidStack(Fluids.WATER,250),FluidAction.EXECUTE);
        basin.inputTank.getCapability().fill(new FluidStack(net.neoforged.neoforge.common.NeoForgeMod.MILK.get(),250),FluidAction.EXECUTE);
        basin.inputInventory.setStackInSlot(0,new ItemStack(Items.OAK_LEAVES));
        var recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("create:mixing/tea")).orElseThrow();
        h.assertTrue(com.simibubi.create.content.processing.basin.BasinRecipe.apply(basin,recipe.value()),"Ponder tea recipe could not run");
        h.assertTrue(basin.getTanks().getSecond().getCapability().drain(500,FluidAction.SIMULATE).getAmount()==500,"Tea example missing output");
        h.succeed();
    }
}
