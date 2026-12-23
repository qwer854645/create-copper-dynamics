package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.BufferPumpBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class BufferBasinOutputTests {
    @GameTest(template="empty")
    public static void fluidBasinChecksEveryHorizontalApproachToBuffer(GameTestHelper h){
        var pumpPos=new BlockPos(3,2,3);
        h.setBlock(pumpPos,CopperDynamics.BUFFER_PUMP.get());
        for(var facing:Direction.values()){
            h.setBlock(pumpPos,h.getBlockState(pumpPos).setValue(dev.ccd.content.BufferPumpBlock.FACING,facing));
            for(var approach:Direction.Plane.HORIZONTAL){
                var basinPos=pumpPos.relative(approach).above();
                h.setBlock(basinPos,CopperDynamics.FLUID_BASIN.get());
                boolean expected=facing.getAxis().isHorizontal();
                h.assertTrue(com.simibubi.create.content.processing.basin.BasinBlock.canOutputTo(h.getLevel(),h.absolutePos(basinPos),approach.getOpposite())==expected,
                    "Wrong buffer target face: outlet="+facing+", basin="+approach);
                h.setBlock(basinPos,net.minecraft.world.level.block.Blocks.AIR);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fluidBasinUpdatesAfterBufferWrenchRotation(GameTestHelper h){
        var pos=new BlockPos(2,2,2);var target=pos.east().below();
        h.setBlock(pos,CopperDynamics.FLUID_BASIN.get());
        h.setBlock(target,CopperDynamics.BUFFER_PUMP.get().defaultBlockState().setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.NORTH));
        h.runAfterDelay(5,()->{
            h.assertTrue(h.getBlockState(pos).getValue(com.simibubi.create.content.processing.basin.BasinBlock.FACING)==Direction.EAST,"Side inlet not selected before rotation");
            com.simibubi.create.content.kinetics.base.KineticBlockEntity.switchToBlockState(h.getLevel(),h.absolutePos(target),h.getBlockState(target).setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.UP));
            h.runAfterDelay(25,()->{
                h.assertTrue(!com.simibubi.create.content.processing.basin.BasinBlock.canOutputTo(h.getLevel(),h.absolutePos(pos),Direction.EAST),"Outlet accepted after rotation");
                h.assertTrue(h.getBlockState(pos).getValue(com.simibubi.create.content.processing.basin.BasinBlock.FACING)==Direction.DOWN,"Basin retained invalid outlet after rotation");
                com.simibubi.create.content.kinetics.base.KineticBlockEntity.switchToBlockState(h.getLevel(),h.absolutePos(target),h.getBlockState(target).setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.SOUTH));
                h.runAfterDelay(25,()->{
                    h.assertTrue(h.getBlockState(pos).getValue(com.simibubi.create.content.processing.basin.BasinBlock.FACING)==Direction.EAST,"Basin failed to rediscover side after rotation");h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeBasinSpoutFillsBufferFromSide(GameTestHelper h){
        basinSpoutFillsBuffer(h,false);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fluidBasinSpoutFillsBufferFromSide(GameTestHelper h){
        basinSpoutFillsBuffer(h,true);
    }
    private static void basinSpoutFillsBuffer(GameTestHelper h,boolean fluidBasin){
        var pos=new BlockPos(2,2,2);var target=pos.east().below();
        h.setBlock(target,CopperDynamics.BUFFER_PUMP.get());
        h.setBlock(pos,fluidBasin?CopperDynamics.FLUID_BASIN.get().defaultBlockState():com.simibubi.create.AllBlocks.BASIN.getDefaultState());
        var basin=(com.simibubi.create.content.processing.basin.BasinBlockEntity)h.getBlockEntity(pos);
        var pump=(BufferPumpBlockEntity)h.getBlockEntity(target);
        var inlet=pump.getBehaviour(com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour.TYPE);
        for(var facing:Direction.values()){
            h.setBlock(target,h.getBlockState(target).setValue(dev.ccd.content.BufferPumpBlock.FACING,facing));
            for(var side:Direction.Plane.HORIZONTAL)h.assertTrue(inlet.canInsertFromSide(side)==facing.getAxis().isHorizontal(),"Basin spout must land on a side of the model, not its outlet axis: "+facing+"/"+side);
            h.assertTrue(com.simibubi.create.content.processing.basin.BasinBlock.canOutputTo(h.getLevel(),h.absolutePos(pos),Direction.EAST)==facing.getAxis().isHorizontal(),"Basin target detection differs from top receiving face: "+facing);
        }
        h.setBlock(target,h.getBlockState(target).setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.NORTH));
        h.assertTrue(com.simibubi.create.content.processing.basin.BasinBlock.canOutputTo(h.getLevel(),h.absolutePos(pos),Direction.EAST),"Native basin did not discover buffer");
        h.runAfterDelay(3,()->{
            h.assertTrue(h.getBlockState(pos).getValue(com.simibubi.create.content.processing.basin.BasinBlock.FACING)==Direction.EAST,"Basin did not automatically select buffer output");
            h.assertTrue(basin.acceptOutputs(java.util.List.of(),java.util.List.of(new FluidStack(Fluids.WATER,500)),false),"Basin rejected fluid output");
            h.runAfterDelay(25,()->{
                h.assertTrue(pump.buffer.getFluidAmount()==500,"Basin spout did not deliver 500 mB to buffer");h.succeed();
            });
        });
    }
}
