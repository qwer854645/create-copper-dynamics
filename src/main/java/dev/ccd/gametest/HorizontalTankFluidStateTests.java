package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.HorizontalSmartTankBlock;
import dev.ccd.content.HorizontalSmartTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class HorizontalTankFluidStateTests {
    @GameTest(template="empty") public static void luminousContentsRefreshAcrossBothHorizontalAxes(GameTestHelper h){
        for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z}){
            var origin=new BlockPos(axis==Direction.Axis.X?1:7,1,1);
            for(int length=0;length<4;length++)for(int vertical=0;vertical<2;vertical++)for(int across=0;across<2;across++)
                h.setBlock(origin.offset(axis==Direction.Axis.X?new BlockPos(length,vertical,across):new BlockPos(across,vertical,length)),
                    CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,axis));
        }
        h.runAfterDelay(6,()->{
            for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z}){
                var origin=new BlockPos(axis==Direction.Axis.X?1:7,1,1);
                var root=(HorizontalSmartTankBlockEntity)h.getBlockEntity(origin);
                root.inventory.fill(new FluidStack(dev.ccd.CCDFluids.HAUNTING.get(),root.inventory.capacity()),FluidAction.EXECUTE);
                root.tick();
                for(int length=0;length<4;length++)for(int vertical=0;vertical<2;vertical++)for(int across=0;across<2;across++){
                    var pos=origin.offset(root.structureOffset(vertical,length,across));
                    var member=h.getBlockEntity(pos);
                    h.assertTrue(member.saveWithFullMetadata(h.getLevel().registryAccess()).getInt("Luminosity")==8,"Luminous member missed: "+axis+" "+pos);
                }
                root.inventory.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);root.tick();
                var far=h.getBlockEntity(origin.offset(root.structureOffset(1,3,1)));
                h.assertTrue(far.saveWithFullMetadata(h.getLevel().registryAccess()).getInt("Luminosity")==0,"Drained end retained light");
            }
            h.succeed();
        });
    }
}
