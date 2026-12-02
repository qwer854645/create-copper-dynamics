package dev.ccd.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import dev.ccd.CopperDynamics;
import dev.ccd.content.SmartFluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ThresholdTargetTests {
    @GameTest(template="empty")
    public static void smartTankSharedCapacityIsCountedOnce(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(pos.east(),AllBlocks.THRESHOLD_SWITCH.getDefaultState()
            .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,Direction.WEST)
            .setValue(com.simibubi.create.content.redstone.DirectedDirectionalBlock.TARGET,net.minecraft.world.level.block.state.properties.AttachFace.WALL));
        h.runAfterDelay(5,()->{
            var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);
            var inventory=tank.inventory;
            inventory.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            inventory.fill(new FluidStack(Fluids.LAVA,500),FluidAction.EXECUTE);
            var sensor=(ThresholdSwitchBlockEntity)h.getBlockEntity(pos.east());
            sensor.updateCurrentLevel();
            h.assertTrue(sensor.currentLevel==1500,"Stock switch read wrong total: "+sensor.currentLevel);
            h.assertTrue(sensor.currentMaxLevel==inventory.capacity(),"Stock switch multiplied shared capacity: "+sensor.currentMaxLevel+" / "+inventory.capacity());
            h.assertTrue(inventory.amount()==1500,"Stock switch changed stored fluid");
            h.succeed();
        });
    }
}
