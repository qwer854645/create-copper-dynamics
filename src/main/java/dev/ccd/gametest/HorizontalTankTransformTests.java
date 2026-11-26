package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.HorizontalSmartTankBlock;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class HorizontalTankTransformTests {
    @GameTest(template="empty") public static void rotationsAndMirrorsPreservePhysicalEndDirection(GameTestHelper h){
        var block=CopperDynamics.HORIZONTAL_SMART_TANK.get();
        for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})for(boolean negative:new boolean[]{false,true}){
            var state=block.defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,axis)
                .setValue(HorizontalSmartTankBlock.NEGATIVE_END,negative).setValue(HorizontalSmartTankBlock.POSITIVE_END,!negative);
            var end=Direction.fromAxisAndDirection(axis,negative?Direction.AxisDirection.NEGATIVE:Direction.AxisDirection.POSITIVE);
            for(var rotation:Rotation.values()){
                var actual=block.rotate(state,rotation);var expected=rotation.rotate(end);
                h.assertTrue(actual.getValue(HorizontalSmartTankBlock.AXIS)==expected.getAxis(),"Rotated axis mismatch");
                h.assertTrue(actual.getValue(HorizontalSmartTankBlock.NEGATIVE_END)==(expected.getAxisDirection()==Direction.AxisDirection.NEGATIVE),"Rotated end mismatch");
                var cycle=state;for(int i=0;i<4;i++)cycle=block.rotate(cycle,Rotation.CLOCKWISE_90);
                h.assertTrue(cycle.equals(state),"Four rotations did not restore state");
            }
            for(var mirror:Mirror.values()){
                var actual=block.mirror(state,mirror);var expected=mirror.mirror(end);
                h.assertTrue(actual.getValue(HorizontalSmartTankBlock.NEGATIVE_END)==(expected.getAxisDirection()==Direction.AxisDirection.NEGATIVE),"Mirrored end mismatch");
                h.assertTrue(block.mirror(actual,mirror).equals(state),"Double mirror did not restore state");
            }
        }
        h.succeed();
    }
}
