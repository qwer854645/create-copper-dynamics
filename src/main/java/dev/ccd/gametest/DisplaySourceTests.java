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
