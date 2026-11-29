package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.CopperWaterBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FixedSourceLifecycleTests {
    @GameTest(template="empty") public static void fixedSourcesRejectStaleTransfers(GameTestHelper h){
        for(var block:java.util.List.of(CopperDynamics.COPPER_WATER_BASIN.get(),CopperDynamics.COPPER_WATER_SUPPLY.get(),CopperDynamics.WIRE_MESH_LAVA_CAGE.get())){
            var pos=new BlockPos(2,2,2);h.setBlock(pos,block);
            var source=(CopperWaterBasinBlockEntity)h.getBlockEntity(pos);
            var cached=source.getTankInventory();var sample=cached.getFluidInTank(0).copyWithAmount(1000);
            var setting=CCDFeatures.CONTENT.get(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath());
            boolean before=setting.get();
            try{
                h.assertTrue(cached.drain(1000,FluidAction.SIMULATE).getAmount()==1000,"Source fixture could not supply");
                setting.set(false);setting.clearCache();
                for(var action:FluidAction.values()){
                    h.assertTrue(cached.drain(1000,action).isEmpty()&&cached.drain(sample,action).isEmpty(),"Disabled fixed source supplied");
                    h.assertTrue(cached.fill(sample,action)==0,"Disabled fixed source accepted input");
                }
                setting.set(true);setting.clearCache();
                h.assertTrue(cached.drain(1000,FluidAction.EXECUTE).getAmount()==1000,"Re-enabled fixed source remained locked");
                h.setBlock(pos,Blocks.AIR);h.setBlock(pos,block);
                for(var action:FluidAction.values())h.assertTrue(cached.drain(sample,action).isEmpty()&&cached.fill(sample,action)==0,"Removed fixed source remained usable");
            }finally{setting.set(before);setting.clearCache();h.setBlock(pos,Blocks.AIR);}
        }h.succeed();
    }
}
