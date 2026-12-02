package dev.ccd.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import dev.ccd.CopperDynamics;
import dev.ccd.compat.CCDDisplaySources;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class DisplaySourceTests {
    @GameTest(template="empty",timeoutTicks=220)
    public static void displayTracksRealPipeFlowAndReturnsToZero(GameTestHelper h){
        var sourcePos=new BlockPos(1,2,2);var meterPos=sourcePos.east();var targetPos=sourcePos.east(2);
        h.setBlock(sourcePos,CopperDynamics.CREATIVE_DELIVERY_TANK.get().defaultBlockState().setValue(CreativeDeliveryTankBlock.FACING,Direction.EAST));
        h.setBlock(meterPos,CopperDynamics.FLOW_METER.get().getAxisState(Direction.Axis.X));
        h.setBlock(targetPos,AllBlocks.FLUID_TANK.getDefaultState());
        h.setBlock(meterPos.above(),AllBlocks.DISPLAY_LINK.getDefaultState().setValue(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock.FACING,Direction.UP));
        boolean[] observed={false};
        h.runAfterDelay(10,()->((CreativeDeliveryTankBlockEntity)h.getBlockEntity(sourcePos)).select(new FluidStack(Fluids.WATER,1000)));
        for(int tick=20;tick<=100;tick+=2)h.runAfterDelay(tick,()->{
            var meter=(FlowMeterBlockEntity)h.getBlockEntity(meterPos);
            var target=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(targetPos);
            var link=(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity)h.getBlockEntity(meterPos.above());
            var context=new DisplayLinkContext(h.getLevel(),link);
            int before=target.getTankInventory().getFluidAmount();
            String text=CCDDisplaySources.read(context,true).getString();
            h.assertTrue(text.startsWith(meter.flowRate+" "),"Display disagrees with live flow meter");
            h.assertTrue(target.getTankInventory().getFluidAmount()==before,"Flow display mutated target inventory");
            observed[0]|=meter.flowRate>0&&before>0;
            target.getTankInventory().drain(Integer.MAX_VALUE,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        });
        h.runAfterDelay(110,()->{
            h.assertTrue(observed[0],"No real transferred fluid and positive flow reading observed");
            ((CreativeDeliveryTankBlockEntity)h.getBlockEntity(sourcePos)).select(FluidStack.EMPTY);
        });
        h.runAfterDelay(200,()->{
            var meter=(FlowMeterBlockEntity)h.getBlockEntity(meterPos);
            h.assertTrue(meter.flowRate==0,"Flow reading remained positive after supply stopped");
            h.succeed();
        });
    }

    @GameTest(template="empty")
    public static void linksReadStorageAndFlowWithoutConsumingFluid(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,CopperDynamics.BUFFER_PUMP.get());
        h.setBlock(pos.above(),AllBlocks.DISPLAY_LINK.getDefaultState().setValue(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock.FACING,Direction.UP));
        h.runAfterDelay(3,()->{
            var link=(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity)h.getBlockEntity(pos.above());
            var context=new DisplayLinkContext(h.getLevel(),link);
            h.assertTrue(context.getSourcePos().equals(h.absolutePos(pos)),"Wrong display fixture source");
            var pump=(BufferPumpBlockEntity)h.getBlockEntity(pos);
            pump.buffer.setFluid(new FluidStack(Fluids.WATER,1250));
            h.assertTrue(DisplaySource.getAll(h.getLevel(),h.absolutePos(pos)).contains(CCDDisplaySources.FLUID_AMOUNT.get()),"Fluid amount source not discoverable");
            String text=CCDDisplaySources.read(context,false).getString();
            h.assertTrue(text.equals(com.simibubi.create.foundation.utility.FluidFormatter.asString(1250,false)),"Wrong amount: "+text);
            h.assertTrue(pump.buffer.getFluidAmount()==1250,"Display consumed fluid");
            h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get());
            ((CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos)).select(new FluidStack(Fluids.WATER,1000));
            h.assertTrue(CCDDisplaySources.read(context,false).equals(net.minecraft.network.chat.Component.translatable("ccd.display_source.infinite")),"Creative source displayed finite capacity");
            h.setBlock(pos,CopperDynamics.FLOW_METER.get());
            ((FlowMeterBlockEntity)h.getBlockEntity(pos)).flowRate=250;
            h.assertTrue(CCDDisplaySources.read(context,true).getString().startsWith("250 "),"Wrong flow display");
            h.succeed();
        });
    }
}
