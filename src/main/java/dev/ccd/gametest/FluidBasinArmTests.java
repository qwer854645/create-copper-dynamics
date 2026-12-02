package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidArmBlockEntity;
import dev.ccd.content.FluidArmCargoItem;
import dev.ccd.content.FluidBasinBlockEntity;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.logistics.FluidArmPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidBasinArmTests {
    @GameTest(template="empty")
    public static void fluidBasinIsSelectableAndTransfersThroughOpenTop(GameTestHelper h) {
        var armPos=new BlockPos(2,2,2);var basinPos=armPos.south();
        h.setBlock(armPos,CopperDynamics.FLUID_ARM.get());
        h.setBlock(basinPos,CopperDynamics.FLUID_BASIN.get());
        h.runAfterDelay(3,()->{
            var level=h.getLevel();var target=h.absolutePos(basinPos);
            h.assertTrue(FluidArmPoint.canTarget(level,target),"Fluid basin not selectable with default arm policy");
            h.assertTrue(FluidArmPoint.targetFace(level,target,Direction.NORTH)==Direction.UP,"Fluid basin did not select open top");
            var arm=(FluidArmBlockEntity)h.getBlockEntity(armPos);
            var basin=(FluidBasinBlockEntity)h.getBlockEntity(basinPos);
            var nativeType=new com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes.BasinType();
            h.assertTrue(nativeType.canCreatePoint(level,target,h.getBlockState(basinPos)),"Native mechanical arm cannot select fluid basin");
            var point=new FluidArmPoint(level,target,h.getBlockState(basinPos),Direction.UP,
                com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.DEPOSIT);
            h.assertTrue(point.isValid(),"Fluid basin point invalid");
            var cargo=FluidArmCargoItem.containing(new FluidStack(Fluids.WATER,1000));
            h.assertTrue(point.insert(arm,cargo,true).isEmpty(),"Simulated basin deposit rejected");
            h.assertTrue(basin.inputTank.getPrimaryHandler().getFluidAmount()==0,"Simulation changed basin");
            h.assertTrue(point.insert(arm,cargo,false).isEmpty(),"Basin deposit rejected");
            h.assertTrue(basin.inputTank.getPrimaryHandler().getFluidAmount()==1000,"Basin did not receive fluid");
            var handler=FluidArmPoint.interactionHandler(level,target,Direction.UP);
            int inputSlot=-1;
            for(int slot=0;slot<handler.getTanks();slot++)
                if(!handler.getFluidInTank(slot).isEmpty()){inputSlot=slot;break;}
            h.assertTrue(inputSlot>=FluidBasinBlockEntity.FLUID_SLOTS,"Native basin input slots should follow output slots");
            var inputExtracted=point.extract(arm,inputSlot,false);
            h.assertTrue(FluidPackageItem.contents(inputExtracted).getAmount()==1000,"Arm could not extract basin input fluid");
            h.assertTrue(basin.inputTank.getPrimaryHandler().getFluidAmount()==0,"Input extraction did not remove fluid");
            basin.inputTank.getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,1000));
            com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour output;
            try {
                var field=com.simibubi.create.content.processing.basin.BasinBlockEntity.class.getDeclaredField("outputTank");
                field.setAccessible(true);
                output=(com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour)field.get(basin);
            } catch (ReflectiveOperationException exception) { throw new RuntimeException(exception); }
            output.getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER,1000));
            int outputSlot=-1;
            for(int slot=0;slot<handler.getTanks();slot++)
                if(!handler.getFluidInTank(slot).isEmpty()){outputSlot=slot;break;}
            h.assertTrue(outputSlot>=0&&outputSlot<FluidBasinBlockEntity.FLUID_SLOTS,"Basin output should have extraction priority");
            var extracted=point.extract(arm,outputSlot,false);
            h.assertTrue(FluidPackageItem.contents(extracted).getAmount()==1000,"Arm could not extract basin fluid");
            h.assertTrue(basin.inputTank.getPrimaryHandler().getFluidAmount()==1000,"Extraction consumed basin input");
            h.assertTrue(output.getPrimaryHandler().getFluidAmount()==0,"Extraction did not remove basin output");
            h.succeed();
        });
    }
}
