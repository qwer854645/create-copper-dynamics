package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class HorizontalTankLayoutMatrixTests {
    @GameTest(template="empty") public static void allAxesSizesStylesAndReloadsKeepModelsConsistent(GameTestHelper h){
        var origin=new BlockPos(1,1,1);
        for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})
            for(int width=1;width<=3;width++)for(int length:new int[]{1,2,3,5,6}){
                var parts=new java.util.ArrayList<HorizontalSmartTankBlockEntity>();
                for(int along=0;along<length;along++)for(int vertical=0;vertical<width;vertical++)for(int across=0;across<width;across++){
                    var offset=axis==Direction.Axis.X?new BlockPos(along,vertical,across):new BlockPos(across,vertical,along);
                    var pos=origin.offset(offset);
                    h.setBlock(pos,CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,axis));
                    var part=(HorizontalSmartTankBlockEntity)h.getBlockEntity(pos);part.preventConnectivityUpdate();
                    part.setController(h.absolutePos(origin));parts.add(part);
                }
                var root=parts.getFirst();root.setWidth(width);root.setHeight(length);root.setWindows(false);
                for(var style:HorizontalTankWindows.Style.values()){
                    if(!style.available(width,length))continue;
                    parts.getLast().toggleWindows();
                    h.assertTrue(root.hasWindow()&&root.windowStyle()==style,"Cycle mismatch "+axis+" "+width+"x"+length);
                    for(var part:parts){
                        var delta=part.getBlockPos().subtract(root.getBlockPos());
                        int along=axis.choose(delta.getX(),0,delta.getZ());
                        int across=axis==Direction.Axis.X?delta.getZ():delta.getX();
                        var expected=HorizontalTankWindows.panel(style,true,width,length,delta.getY(),along,across);
                        var state=part.getBlockState();
                        h.assertTrue(state.getValue(HorizontalSmartTankBlock.PANEL)==expected,"Incorrect member panel");
                        h.assertTrue(state.getValue(HorizontalSmartTankBlock.BOTTOM)==(along==(axis==Direction.Axis.Z?length-1:0)),"Incorrect bottom cap");
                        h.assertTrue(state.getValue(HorizontalSmartTankBlock.TOP)==(along==(axis==Direction.Axis.Z?0:length-1)),"Incorrect top cap");
                        var saved=part.saveWithFullMetadata(h.getLevel().registryAccess());
                        part.loadWithComponents(saved,h.getLevel().registryAccess());part.notifyMultiUpdated();
                        h.assertTrue(part.getBlockState().getValue(HorizontalSmartTankBlock.PANEL)==expected,"Reload changed panel");
                    }
                }
                parts.getLast().toggleWindows();h.assertTrue(!root.hasWindow(),"Cycle failed to close");
                root.setWindows(true);
                for(var part:parts)h.setBlock(part.getBlockPos().subtract(h.absolutePos(BlockPos.ZERO)),net.minecraft.world.level.block.Blocks.AIR);
            }
        h.succeed();
    }
}
