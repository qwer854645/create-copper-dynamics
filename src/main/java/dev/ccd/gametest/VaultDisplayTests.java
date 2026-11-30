package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.compat.VaultDisplayStorage;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class VaultDisplayTests {
    @GameTest(template="empty") public static void everyShellHasReadOnlyDisplayWithoutExtraPorts(GameTestHelper h){
        var root=h.absolutePos(new BlockPos(3,2,3));var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.getLevel().setBlock(root,block.defaultBlockState(),3);
        block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
        var owner=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);
        owner.tank.fill(new FluidStack(Fluids.WATER,4321),FluidAction.EXECUTE);
        for(var pos:FluidSourceVaultBlock.volume(root)){
            var display=VaultDisplayStorage.snapshot(h.getLevel(),pos);
            h.assertTrue(display!=null&&display.getFluidInTank(0).getAmount()==4321,"Shell display missing");
            display.getFluidInTank(0).setAmount(1);
            for(var action:FluidAction.values())h.assertTrue(display.fill(new FluidStack(Fluids.WATER,100),action)==0&&display.drain(100,action).isEmpty(),"Inspection allowed transfer");
            for(var side:Direction.values())h.assertTrue((h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,side)!=null)==FluidSourceVaultBlock.isFluidPort(pos,h.getLevel().getBlockState(pos),side),"Inspection opened extra port");
        }
        h.assertTrue(owner.tank.getFluidAmount()==4321,"Inspection modified inventory");h.succeed();
    }
}
