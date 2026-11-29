package dev.ccd.gametest;

import dev.ccd.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PackagePortLifecycleTests {
    @GameTest(template="empty") public static void cachedPackagePortsRejectDisabledAndRemovedOwners(GameTestHelper h){
        for(var block:java.util.List.of(CopperDynamics.FLUID_PACKAGER.get(),CopperDynamics.FLUID_REPACKAGER.get())){
            var pos=new BlockPos(2,2,2);h.setBlock(pos,block);
            var cached=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,h.absolutePos(pos),null);
            h.assertTrue(cached!=null&&cached.getSlots()>0,"Package port fixture missing");
            var setting=CCDFeatures.CONTENT.get(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath());boolean before=setting.get();
            try{
                setting.set(false);setting.clearCache();
                for(boolean simulate:new boolean[]{true,false}){
                    h.assertTrue(cached.insertItem(0,new ItemStack(Items.IRON_INGOT),simulate).getCount()==1,"Disabled package port accepted input");
                    h.assertTrue(cached.extractItem(0,1,simulate).isEmpty(),"Disabled package port released output");
                }
                setting.set(true);setting.clearCache();h.assertTrue(cached.getSlots()>0,"Package port did not recover");
                h.setBlock(pos,Blocks.AIR);h.setBlock(pos,block);
                h.assertTrue(cached.getSlots()==0&&cached.extractItem(0,1,false).isEmpty(),"Removed package port remained usable");
            }finally{setting.set(before);setting.clearCache();h.setBlock(pos,Blocks.AIR);}
        }h.succeed();
    }
}
