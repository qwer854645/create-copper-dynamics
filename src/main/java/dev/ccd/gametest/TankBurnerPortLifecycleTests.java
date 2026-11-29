package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.TankBlazeBurnerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class TankBurnerPortLifecycleTests {
    @GameTest(template="empty") public static void cachedBurnerReservoirStopsOnDisableAndReplacement(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
        var burner=(TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);
        var pipe=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),null);
        var open=burner.openFluidHandler();var lava=new FluidStack(Fluids.LAVA,1000);
        h.assertTrue(pipe!=null&&pipe.fill(lava,FluidAction.EXECUTE)==1000,"Burner fixture could not fill");
        var displayed=pipe.getFluidInTank(0);displayed.setAmount(1);
        h.assertTrue(burner.tank.getFluidAmount()==1000,"Display access leaked mutable inventory");
        var setting=CCDFeatures.CONTENT.get("tank_blaze_burner");boolean before=setting.get();
        try{
            setting.set(false);setting.clearCache();
            for(var port:java.util.List.of(pipe,open))for(var action:FluidAction.values()){
                h.assertTrue(port.fill(lava,action)==0,"Disabled burner accepted fuel");
                h.assertTrue(port.drain(500,action).isEmpty()&&port.drain(lava,action).isEmpty(),"Disabled burner released fuel");
            }
            h.assertTrue(burner.tank.getFluidAmount()==1000,"Disabled burner lost fuel");
            setting.set(true);setting.clearCache();
            h.assertTrue(open.drain(500,FluidAction.EXECUTE).getAmount()==500,"Re-enabled burner remained locked");
            h.setBlock(pos,Blocks.AIR);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
            for(var port:java.util.List.of(pipe,open))for(var action:FluidAction.values())
                h.assertTrue(port.fill(lava,action)==0&&port.drain(500,action).isEmpty(),"Removed burner reservoir remained usable");
        }finally{setting.set(before);setting.clearCache();}
        h.succeed();
    }
}
