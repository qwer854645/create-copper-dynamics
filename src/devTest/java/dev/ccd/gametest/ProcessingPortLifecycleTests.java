package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ProcessingPortLifecycleTests {
    @GameTest(template="empty") public static void cachedCollectorAndAtomizerPortsRespectOwnerLifecycle(GameTestHelper h){
        for(var block:java.util.List.of(CopperDynamics.COPPER_COLLECTION_GRATE.get(),CopperDynamics.SMART_COLLECTION_GRATE.get(),CopperDynamics.FLUID_ATOMIZER.get())){
            var pos=new BlockPos(2,2,2);h.setBlock(pos,block);
            var cached=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),null);
            var fluid=new FluidStack(Fluids.WATER,1000);
            h.assertTrue(cached!=null&&cached.fill(fluid,FluidAction.EXECUTE)==1000,"Port fixture could not fill");
            var setting=CCDFeatures.CONTENT.get(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath());
            boolean before=setting.get();
            try{
                setting.set(false);setting.clearCache();
                for(var action:FluidAction.values()){
                    h.assertTrue(cached.fill(fluid,action)==0,"Disabled port accepted fluid");
                    h.assertTrue(cached.drain(500,action).isEmpty()&&cached.drain(fluid,action).isEmpty(),"Disabled port released fluid");
                }
                setting.set(true);setting.clearCache();
                h.assertTrue(cached.drain(500,FluidAction.EXECUTE).getAmount()==500,"Port did not preserve cargo or recover");
                h.setBlock(pos,Blocks.AIR);h.setBlock(pos,block);
                for(var action:FluidAction.values())h.assertTrue(cached.fill(fluid,action)==0&&cached.drain(500,action).isEmpty(),"Removed port remained usable");
            }finally{setting.set(before);setting.clearCache();h.setBlock(pos,Blocks.AIR);}
        }h.succeed();
    }
}
