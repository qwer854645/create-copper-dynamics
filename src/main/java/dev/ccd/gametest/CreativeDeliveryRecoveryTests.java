package dev.ccd.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ccd.CopperDynamics;
import dev.ccd.content.CreativeDeliveryTankBlock;
import dev.ccd.content.CreativeDeliveryTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CreativeDeliveryRecoveryTests {
    @GameTest(template="empty", timeoutTicks=300)
    public static void playerPlacedBufferRefreshesExistingValveEndpoint(GameTestHelper h) {
        var pos=new BlockPos(1,2,2);
        h.getLevel().setBlockAndUpdate(h.absolutePos(pos),CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState()
            .setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        h.runAfterDelay(5,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000)));
        h.runAfterDelay(40,()->h.getLevel().setBlockAndUpdate(h.absolutePos(pos.east()),CopperDynamics.REDSTONE_FLUID_VALVE.get().defaultBlockState()
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.FACING,Direction.UP)
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.AXIS_ALONG_FIRST_COORDINATE,false)));
        h.runAfterDelay(80,()->h.getLevel().setBlockAndUpdate(h.absolutePos(pos.east(2)),CopperDynamics.BUFFER_PUMP.get().defaultBlockState()
            .setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.WEST)));
        h.runAfterDelay(200,()->{
            var buffer=(dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos.east(2));
            h.assertTrue(buffer.buffer.getFluidAmount()>0,"Player-style placement left valve endpoint stale with unpowered buffer facing source");
            h.succeed();
        });
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void creativeSourcePlacedBeforeValveAndBufferStartsDelivery(GameTestHelper h) {
        var pos=new BlockPos(1,2,2);
        h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState()
            .setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        h.runAfterDelay(5,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000)));
        h.runAfterDelay(40,()->h.setBlock(pos.east(),CopperDynamics.REDSTONE_FLUID_VALVE.get().defaultBlockState()
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.FACING,Direction.UP)
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.AXIS_ALONG_FIRST_COORDINATE,false)));
        h.runAfterDelay(80,()->h.setBlock(pos.east(2),CopperDynamics.BUFFER_PUMP.get().defaultBlockState()
            .setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.EAST)));
        h.runAfterDelay(200,()->{
            var buffer=(dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos.east(2));
            h.assertTrue(buffer.buffer.getFluidAmount()>0,"Source placed first did not start delivery after valve and buffer were added");
            h.succeed();
        });
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void creativeSourceFeedsBufferThroughReopenedRedstoneValve(GameTestHelper h) {
        var pos=new BlockPos(1,2,2);
        h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState()
            .setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        h.setBlock(pos.east(),CopperDynamics.REDSTONE_FLUID_VALVE.get().defaultBlockState()
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.FACING,Direction.UP)
            .setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.AXIS_ALONG_FIRST_COORDINATE,false));
        h.setBlock(pos.east(2),CopperDynamics.BUFFER_PUMP.get().defaultBlockState()
            .setValue(dev.ccd.content.BufferPumpBlock.FACING,Direction.EAST));
        h.runAfterDelay(10,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000)));
        h.runAfterDelay(75,()->{
            var buffer=(dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos.east(2));
            h.assertTrue(buffer.buffer.getFluidAmount()>0,"Creative source did not feed buffer through open valve");
            h.setBlock(pos.east().above(),Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(100,()->{
            ((dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos.east(2))).buffer.setFluid(FluidStack.EMPTY);
            h.setBlock(pos.east().above(),Blocks.AIR);
        });
        h.runAfterDelay(180,()->{
            var buffer=(dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos.east(2));
            h.assertTrue(buffer.buffer.getFluidAmount()>0,"Creative source did not resume through reopened valve");
            h.succeed();
        });
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void selectedSourceRecoversAfterRemotePipeReplacement(GameTestHelper h) {
        var pos=new BlockPos(1,2,2);
        h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState()
            .setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        for(int i=1;i<=3;i++)h.setBlock(pos.east(i),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
        h.setBlock(pos.east(4),AllBlocks.FLUID_TANK.getDefaultState());
        h.runAfterDelay(10,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000)));
        h.runAfterDelay(75,()->{
            var target=(FluidTankBlockEntity)h.getBlockEntity(pos.east(4));
            h.assertTrue(target.getTankInventory().getFluidAmount()>0,"Initial creative delivery failed");
            h.setBlock(pos.east(2),Blocks.AIR);
            target.getTankInventory().setFluid(FluidStack.EMPTY);
        });
        h.runAfterDelay(100,()->h.setBlock(pos.east(2),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X)));
        h.runAfterDelay(180,()->{
            var target=(FluidTankBlockEntity)h.getBlockEntity(pos.east(4));
            h.assertTrue(target.getTankInventory().getFluidAmount()>0,"Creative delivery did not recover after remote pipe replacement");
            h.succeed();
        });
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void sourceChangesFluidAfterDrainingStoredPipeContents(GameTestHelper h) {
        var pos=new BlockPos(1,2,2);
        h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState()
            .setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        for(int i=1;i<=3;i++)h.setBlock(pos.east(i),AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X));
        h.setBlock(pos.east(4),AllBlocks.FLUID_TANK.getDefaultState());
        h.runAfterDelay(10,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000)));
        h.runAfterDelay(75,()->{
            var target=(FluidTankBlockEntity)h.getBlockEntity(pos.east(4));
            h.assertTrue(target.getTankInventory().getFluidAmount()>0,"Initial creative delivery failed");
            target.getTankInventory().setFluid(FluidStack.EMPTY);
            ((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(com.simibubi.create.AllFluids.CHOCOLATE.get(),1000));
            if(dev.ccd.compat.pnp.PnPCompat.active())for(int i=1;i<=3;i++){
                var store=de.devin.pipesnphysics.engine.store.PipeStore.at(h.getLevel(),h.absolutePos(pos.east(i)));
                if(store!=null){store.extract(Integer.MAX_VALUE);store.flush();}
            }
        });
        // PnP pipes own finite fluid cargo. Let the old water leave the target
        // instead of expecting the new source to replace water in a closed tank.
        for(int tick=80;tick<180;tick+=5)h.runAfterDelay(tick,()->{
            var target=(FluidTankBlockEntity)h.getBlockEntity(pos.east(4));
            if(target.getTankInventory().getFluid().getFluid()==Fluids.WATER)
                target.getTankInventory().drain(Integer.MAX_VALUE,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        });
        h.runAfterDelay(180,()->{
            var target=(FluidTankBlockEntity)h.getBlockEntity(pos.east(4));
            h.assertTrue(target.getTankInventory().getFluid().getFluid()==com.simibubi.create.AllFluids.CHOCOLATE.get(),"Changed creative fluid did not reach target: "+target.getTankInventory().getFluid()+", pipes="+h.getBlockState(pos.east())+" / "+h.getBlockState(pos.east(2))+" / "+h.getBlockState(pos.east(3)));
            h.succeed();
        });
    }
}
