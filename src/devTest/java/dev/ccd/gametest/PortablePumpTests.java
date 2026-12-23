package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.PortableFluidPumpBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PortablePumpTests {
    @GameTest(template="empty") public static void indicatorFollowsManualAndMechanicalReversals(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.PORTABLE_PUMP.get());
        var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
        pump.turn(false);
        h.assertTrue(!pump.getBlockState().getValue(dev.ccd.content.PortablePumpBaseBlock.REVERSED),"Forward hand indicator reversed");
        pump.turn(true);
        h.assertTrue(pump.getBlockState().getValue(dev.ccd.content.PortablePumpBaseBlock.REVERSED),"Reverse hand indicator stayed forward");
        for(int i=0;i<10;i++)pump.tick();
        h.assertTrue(pump.getBlockState().getValue(dev.ccd.content.PortablePumpBaseBlock.REVERSED),"Stopping reset indicator");
        pump.setSpeed(64);pump.onSpeedChanged(0);
        h.assertTrue(!pump.getBlockState().getValue(dev.ccd.content.PortablePumpBaseBlock.REVERSED),"Mechanical forward indicator stale");
        pump.setSpeed(-64);pump.onSpeedChanged(64);
        h.assertTrue(pump.getBlockState().getValue(dev.ccd.content.PortablePumpBaseBlock.REVERSED),"Mechanical reverse indicator stale");
        h.succeed();
    }
    @GameTest(template="empty") public static void handBoostKeepsShaftSpeedAndDoesNotStack(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.PORTABLE_PUMP.get());
        var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
        pump.turn(false);
        h.assertTrue(pump.getGeneratedSpeed()==32&&pump.getTheoreticalSpeed()==32,"Boost changed shaft RPM");
        h.assertTrue(pump.targetFlow()==128&&pump.flowPressure()==256,"Hand boost missing");
        pump.turn(false);h.assertTrue(pump.targetFlow()==128,"Repeated turn stacked boost");
        pump.setSpeed(16);h.assertTrue(pump.targetFlow()==64,"Hand boost disappeared when current speed differed from generated speed");
        pump.setSpeed(32);
        pump.turn(true);h.assertTrue(pump.getGeneratedSpeed()==-32&&pump.targetFlow()==128,"Reverse hand boost differs");
        for(int i=0;i<9;i++){
            h.assertTrue(pump.targetFlow()==128,"Hand boost ended before manual work expired");
            pump.tick();
        }
        h.assertTrue(pump.targetFlow()==128,"Last manual tick lost boost");pump.tick();
        h.assertTrue(pump.targetFlow()==0&&pump.getGeneratedSpeed()==0,"Hand boost did not expire");
        pump.turn(false);
        h.setBlock(pos.east(),com.simibubi.create.AllBlocks.SHAFT.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,Direction.Axis.X));
        pump.setSource(h.absolutePos(pos.east()));pump.setSpeed(64);
        h.assertTrue(pump.hasSource(),"External drive fixture missing source");
        h.assertTrue(pump.targetFlow()==64,"External drive received hand boost");
        pump.setSpeed(512);h.assertTrue(pump.targetFlow()==256,"External drive exceeded cap");
        h.succeed();
    }
    @GameTest(template="empty") public static void flowScalesWithRpmAndCapsAt256(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.PORTABLE_PUMP.get());
        var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
        // No manual timer has been started: source-free pumping still gets the bonus.
        pump.setSpeed(32);h.assertTrue(pump.targetFlow()==128,"Source-free boost depended on manual timer");
        h.setBlock(pos.east(),com.simibubi.create.AllBlocks.SHAFT.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,Direction.Axis.X));
        pump.setSource(h.absolutePos(pos.east()));
        h.assertTrue(pump.hasSource(),"Mechanical drive fixture missing source");
            for(int rpm:new int[]{0,16,32,64,128,256,512,-32,-256}){
                pump.setSpeed(rpm);int expected=Math.min(256,Math.abs(rpm));
                h.assertTrue(pump.targetFlow()==expected,"Flow did not follow RPM: "+rpm);
                h.assertTrue(pump.flowPressure()==expected*2f,"Native pressure conversion mismatch");
            }
        h.assertTrue(pump.targetRange()==6,"Portable range must remain fixed");h.succeed();
    }
    @GameTest(template="empty") public static void handDriveSaveReloadRestoresRemainingTimeAndDirection(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.PORTABLE_PUMP.get());
        var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
        pump.turn(true);
        for(int i=0;i<3;i++)pump.tick();
        var saved=pump.saveWithFullMetadata(h.getLevel().registryAccess());
        h.assertTrue(saved.getInt("ManualTicks")==7&&saved.getBoolean("ManualBackwards"),"Manual source state was not saved");
        pump=new PortableFluidPumpBlockEntity(h.absolutePos(pos),h.getBlockState(pos));
        pump.setLevel(h.getLevel());pump.loadWithComponents(saved,h.getLevel().registryAccess());
        h.assertTrue(pump.getGeneratedSpeed()==-32&&pump.getTheoreticalSpeed()==-32,"Reload changed hand-drive direction: generated="+pump.getGeneratedSpeed()+", theoretical="+pump.getTheoreticalSpeed()+", saved="+saved);
        for(int i=0;i<6;i++)pump.tick();
        h.assertTrue(pump.getGeneratedSpeed()==-32,"Reload discarded remaining hand-drive time");
        pump.tick();
        h.assertTrue(pump.getGeneratedSpeed()==0&&pump.getTheoreticalSpeed()==0,"Reloaded hand drive did not expire");
        h.succeed();
    }
    @GameTest(template="empty") public static void allPortablePosesRotateShapeAndShaft(GameTestHelper h){
        var block=CopperDynamics.PORTABLE_PUMP.get();var pos=new BlockPos(2,2,2);
        for(var front:Direction.values())for(int roll=0;roll<4;roll++){
            var state=block.defaultBlockState().setValue(dev.ccd.content.PortablePumpBaseBlock.FACING,front).setValue(dev.ccd.content.PortablePumpBaseBlock.ROLL,roll);
            h.setBlock(pos,state);var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
            pump.stroke=0;var expanded=block.getShape(state,h.getLevel(),h.absolutePos(pos),net.minecraft.world.phys.shapes.CollisionContext.empty()).bounds();
            var collision=block.getCollisionShape(state,h.getLevel(),h.absolutePos(pos),net.minecraft.world.phys.shapes.CollisionContext.empty());
            pump.stroke=1;var compressed=block.getShape(state,h.getLevel(),h.absolutePos(pos),net.minecraft.world.phys.shapes.CollisionContext.empty()).bounds();
            h.assertTrue(!net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(collision,block.getCollisionShape(state,h.getLevel(),h.absolutePos(pos),net.minecraft.world.phys.shapes.CollisionContext.empty()),net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),"Collision changed with bellows stroke");
            h.assertTrue(collision.bounds().equals(expanded),"Stable collision differs from expanded profile");
            var strokeAxis=dev.ccd.content.PumpOrientation.side(state,dev.ccd.content.PortablePumpBaseBlock.ROLL,Direction.UP).getAxis();
            double a=strokeAxis.choose(expanded.getXsize(),expanded.getYsize(),expanded.getZsize());
            double b=strokeAxis.choose(compressed.getXsize(),compressed.getYsize(),compressed.getZsize());
            h.assertTrue(a>b,"Rotated bellows shape did not compress: "+front+"/"+roll);
            int shafts=0;for(var side:Direction.values())if(block.hasShaftTowards(h.getLevel(),h.absolutePos(pos),state,side)){shafts++;h.assertTrue(side.getAxis()!=front.getAxis(),"Shaft overlaps mouth");}
            h.assertTrue(shafts==2,"Wrong shaft count");
        }h.succeed();
    }
    @GameTest(template="empty") public static void handDrivePowersShaftAndStops(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,CopperDynamics.PORTABLE_PUMP.get().defaultBlockState());
        h.setBlock(pos.east(),com.simibubi.create.AllBlocks.SHAFT.getDefaultState()
            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,Direction.Axis.X));
        h.runAfterDelay(3,()->{
            var pump=(PortableFluidPumpBlockEntity)h.getBlockEntity(pos);
            pump.turn(false);
            h.runAfterDelay(2,()->{
                var shaft=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)h.getBlockEntity(pos.east());
                h.assertTrue(shaft.getSpeed()==32,"Hand drive did not power adjacent shaft");
                h.assertTrue(pump.calculateAddedStressCapacity()>pump.calculateStressApplied(),"No spare capacity for external devices");
                var state=pump.getBlockState();
                var flipped=CopperDynamics.PORTABLE_PUMP.get().getRotatedBlockState(state,Direction.UP);
                 h.assertTrue(flipped.getValue(dev.ccd.content.PortableFluidPumpBlock.FACING)==state.getValue(dev.ccd.content.PortableFluidPumpBlock.FACING).getClockWise(Direction.Axis.Y),"Wrench did not rotate body");
                h.assertTrue(!pump.isPullingOnSide(true),"Positive speed must push at front");
                pump.turn(true);
                h.assertTrue(pump.getGeneratedSpeed()==-32&&pump.isPullingOnSide(true),"Sneaking must reverse shaft and flow");
                h.runAfterDelay(12,()->{
                    h.assertTrue(shaft.getSpeed()==0,"Manual source did not stop");h.succeed();
                });
            });
        });
    }
}
