package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.HorizontalSmartTankBlock;
import dev.ccd.content.HorizontalSmartTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class HorizontalTankCornerRemovalTests {
    @GameTest(template="empty") public static void removedEndCornerRebuildsRemainingPanels(GameTestHelper h){
        var origin=new BlockPos(1,1,1);
        for(int x=0;x<3;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++)
            h.setBlock(origin.offset(x,y,z),CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,Direction.Axis.X));
        h.runAfterDelay(6,()->{
            var root=((HorizontalSmartTankBlockEntity)h.getBlockEntity(origin)).getControllerBE();root.setWindows(true);
            h.setBlock(origin.offset(2,1,1),net.minecraft.world.level.block.Blocks.AIR);
            h.runAfterDelay(8,()->{
                for(int x=0;x<3;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++){
                    var pos=origin.offset(x,y,z);
                    if(!(h.getLevel().getBlockEntity(h.absolutePos(pos)) instanceof HorizontalSmartTankBlockEntity part))continue;
                    var controller=(HorizontalSmartTankBlockEntity)part.getControllerBE();h.assertTrue(controller!=null,"Orphan tank after split");
                    var delta=part.getBlockPos().subtract(controller.getBlockPos());int along=delta.getX();
                    var state=part.getBlockState();
                    h.assertTrue(state.getValue(HorizontalSmartTankBlock.TOP)==(along==controller.getHeight()-1),"Stale connected end cap");
                    h.assertTrue(state.getValue(HorizontalSmartTankBlock.BOTTOM)==(along==0),"Stale bottom cap");
                    var expected=dev.ccd.content.HorizontalTankWindows.panel(controller.windowStyle(),controller.hasWindow(),controller.getWidth(),controller.getHeight(),delta.getY(),along,delta.getZ());
                    h.assertTrue(state.getValue(HorizontalSmartTankBlock.PANEL)==expected,"Stale panel after corner removal");
                }
                h.succeed();
            });
        });
    }
}
