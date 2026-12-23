package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.HorizontalSmartTankBlock;
import dev.ccd.content.HorizontalSmartTankBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class HorizontalTankWindowTests {
    @GameTest(template="empty") public static void formedTankThirdsWindowsMoveInwardWhenWrenched(GameTestHelper h){
        var origin=new BlockPos(1,1,1);
        for(int x=0;x<5;x++)h.setBlock(origin.east(x),CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,Direction.Axis.X));
        h.runAfterDelay(8,()->{
            var root=(HorizontalSmartTankBlockEntity)((HorizontalSmartTankBlockEntity)h.getBlockEntity(origin)).getControllerBE();
            h.assertTrue(root!=null&&root.getHeight()==5,"Five-block vessel failed to form");
            root.setWindows(false);root.toggleWindows();root.toggleWindows();
            h.assertTrue(root.windowStyle()==dev.ccd.content.HorizontalTankWindows.Style.ENDS,"End windows not selected");
            for(int along=0;along<5;along++)h.assertTrue((h.getBlockState(origin.east(along)).getValue(HorizontalSmartTankBlock.PANEL)!=dev.ccd.content.HorizontalTankWindows.Panel.CLOSED)==(along==0||along==4),"End layout wrong");
            root.toggleWindows();
            h.assertTrue(root.windowStyle()==dev.ccd.content.HorizontalTankWindows.Style.THIRDS,"Thirds mode was skipped");
            for(int along=0;along<5;along++)h.assertTrue((h.getBlockState(origin.east(along)).getValue(HorizontalSmartTankBlock.PANEL)!=dev.ccd.content.HorizontalTankWindows.Panel.CLOSED)==(along==1||along==3),"Thirds windows did not move inward");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void temporarySingleMembersKeepInheritedWindowStyle(GameTestHelper h){
        var pos=new BlockPos(1,1,1);h.setBlock(pos,CopperDynamics.HORIZONTAL_SMART_TANK.get());
        var tank=(HorizontalSmartTankBlockEntity)h.getBlockEntity(pos);tank.preventConnectivityUpdate();
        for(var style:dev.ccd.content.HorizontalTankWindows.Style.values()){
            tank.setExtraData(new HorizontalSmartTankBlockEntity.WindowSettings(true,style));
            tank.notifyMultiUpdated();
            h.assertTrue(tank.windowStyle()==style,"Temporary single-block dimensions reset inherited style");
            tank.setWidth(3);tank.setHeight(6);tank.notifyMultiUpdated();
            h.assertTrue(tank.windowStyle()==style,"Restored dimensions lost inherited style");
            tank.setWidth(1);tank.setHeight(1);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void thirdsLayoutMatchesConnectedPlacementIntervals(GameTestHelper h){
        for(int length=3;length<=12;length++){
            int inset=Math.max(1,length/3-1);
            for(int along=0;along<length;along++){
                var panel=dev.ccd.content.HorizontalTankWindows.panel(dev.ccd.content.HorizontalTankWindows.Style.THIRDS,true,3,length,1,along,0);
                h.assertTrue((panel!=dev.ccd.content.HorizontalTankWindows.Panel.CLOSED)==(along==inset||along==length-1-inset),"Incorrect thirds layout at length "+length);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void stylesCyclePersistAndSkipUnavailableLayouts(GameTestHelper h){
        var pos=new BlockPos(1,1,1);h.setBlock(pos,CopperDynamics.HORIZONTAL_SMART_TANK.get());
        var tank=(HorizontalSmartTankBlockEntity)h.getBlockEntity(pos);tank.preventConnectivityUpdate();
        tank.setWidth(3);tank.setHeight(6);tank.setWindows(false);
        for(var style:dev.ccd.content.HorizontalTankWindows.Style.values()){
            tank.toggleWindows();h.assertTrue(tank.hasWindow()&&tank.windowStyle()==style,"Incorrect window cycle");
            var tag=tank.saveWithFullMetadata(h.getLevel().registryAccess());tank.loadWithComponents(tag,h.getLevel().registryAccess());
            h.assertTrue(tank.windowStyle()==style,"Window style lost on reload");
        }
        tank.toggleWindows();h.assertTrue(!tank.hasWindow(),"Cycle did not close windows");
        tank.setWidth(1);tank.setHeight(1);tank.toggleWindows();tank.toggleWindows();
        h.assertTrue(!tank.hasWindow(),"Unavailable modes were not skipped");
        h.succeed();
    }
    @GameTest(template="empty") public static void memberWindowToggleUsesControllerDimensions(GameTestHelper h){
        for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})for(int width=1;width<=3;width++){
            var origin=new BlockPos(1,1,1);
            var parts=new java.util.ArrayList<HorizontalSmartTankBlockEntity>();
            for(int length=0;length<3;length++)for(int x=0;x<width;x++)for(int z=0;z<width;z++){
                var offset=axis==Direction.Axis.X?new BlockPos(length,x,z):new BlockPos(x,z,length);
                var pos=origin.offset(offset);
                h.setBlock(pos,CopperDynamics.HORIZONTAL_SMART_TANK.get().defaultBlockState().setValue(HorizontalSmartTankBlock.AXIS,axis));
                var part=(HorizontalSmartTankBlockEntity)h.getBlockEntity(pos);
                part.preventConnectivityUpdate();part.setController(h.absolutePos(origin));parts.add(part);
            }
            var root=parts.getFirst();root.setWidth(width);root.setHeight(3);
            for(boolean enabled:new boolean[]{false,true,false,true}){
                parts.getLast().setWindows(enabled);
                int windows=0;
                for(var part:parts){
                    var state=part.getBlockState();
                    h.assertTrue(part.hasWindow()==enabled,"Member window state not synchronized");
                    if(state.getValue(HorizontalSmartTankBlock.PANEL)!=dev.ccd.content.HorizontalTankWindows.Panel.CLOSED)windows++;
                    int index=axis.choose(part.getBlockPos().getX()-h.absolutePos(origin).getX(),0,part.getBlockPos().getZ()-h.absolutePos(origin).getZ());
                    h.assertTrue(state.getValue(HorizontalSmartTankBlock.POSITIVE_END)==(index==2),"Toggle changed end cap");
                }
                h.assertTrue(windows==(enabled?(width==3?18:width*width*3):0),"Wrong number of window models");
            }
            for(var part:parts)h.setBlock(part.getBlockPos().subtract(h.absolutePos(BlockPos.ZERO)),net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }
}
