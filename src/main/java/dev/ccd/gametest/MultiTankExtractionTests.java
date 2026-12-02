package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class MultiTankExtractionTests {
    @GameTest(template="empty")
    public static void filteredHatchAndFaucetAggregateNativeBasinTanks(GameTestHelper h) {
        var basinPos=new BlockPos(2,2,2);
        h.setBlock(basinPos,CopperDynamics.FLUID_BASIN.get());
        h.setBlock(basinPos.south(),CopperDynamics.SMART_FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.NORTH));
        h.setBlock(basinPos.east(),CopperDynamics.FAUCET.get().defaultBlockState().setValue(FaucetBlock.FACING,Direction.EAST).setValue(FaucetBlock.OPEN,true));
        h.runAfterDelay(3,()->{
            var basin=(FluidBasinBlockEntity)h.getBlockEntity(basinPos);
            var output=basin.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.OUTPUT);
            basin.inputTank.getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,750));
            output.getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,250));
            var hatch=(SmartFluidHatchBlockEntity)h.getBlockEntity(basinPos.south());
            var faucet=(FaucetBlockEntity)h.getBlockEntity(basinPos.east());
            for(var handler:java.util.List.of(hatch.interactionHandler(Direction.SOUTH),faucet.armOutlet())){
                var simulated=handler.drain(1000,FluidAction.SIMULATE);
                h.assertTrue(simulated.getAmount()==1000,"Wrapper limited extraction to first basin tank: "+simulated);
                h.assertTrue(output.getPrimaryHandler().getFluidAmount()==250&&basin.inputTank.getPrimaryHandler().getFluidAmount()==750,"Simulation changed source");
            }
            var actual=hatch.interactionHandler(Direction.SOUTH).drain(500,FluidAction.EXECUTE);
            h.assertTrue(actual.getAmount()==500,"Combined extraction amount incorrect");
            h.assertTrue(output.getPrimaryHandler().getFluidAmount()==0&&basin.inputTank.getPrimaryHandler().getFluidAmount()==500,"Native output-first extraction order changed");
            h.succeed();
        });
    }
}
