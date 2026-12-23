package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidAtomizerBlock;
import dev.ccd.content.FluidAtomizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class AtomizerAirflowTests {
    @GameTest(template="empty")
    public static void bothRotationDirectionsBlowOutward(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        for(var facing:Direction.values()){
            h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get().defaultBlockState().setValue(FluidAtomizerBlock.FACING,facing));
            var be=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
            float distance=0;
            for(float speed:new float[]{64,-64}){
                be.setSpeed(speed);be.getAirCurrent().rebuild();
                h.assertTrue(be.getAirFlowDirection()==facing,"Airflow reversed for "+facing+" at "+speed);
                h.assertTrue(be.getAirCurrent().pushing,"Atomizer sucks for "+facing+" at "+speed);
                if(speed>0)distance=be.getAirCurrent().maxDistance;
                else h.assertTrue(be.getAirCurrent().maxDistance==distance,"Equal RPM has unequal reach");
            }
            be.setSpeed(0);
            h.assertTrue(be.getAirFlowDirection()==null,"Stopped atomizer has airflow");
        }
        h.succeed();
    }
}
