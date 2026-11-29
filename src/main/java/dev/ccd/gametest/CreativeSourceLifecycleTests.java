package dev.ccd.gametest;

import dev.ccd.CCDFeatures;
import dev.ccd.CopperDynamics;
import dev.ccd.content.CreativeDeliveryTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CreativeSourceLifecycleTests {
    @GameTest(template="empty")
    public static void cachedCreativeSourceCannotSupplyAfterDisableOrReplacement(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get());
        var source=(CreativeDeliveryTankBlockEntity)h.getBlockEntity(pos);
        source.select(new FluidStack(Fluids.WATER,1000));
        var cached=source.handler;
        var setting=CCDFeatures.CONTENT.get("creative_delivery_fluid_tank");boolean before=setting.get();
        try{
            h.assertTrue(cached.drain(1000,FluidAction.SIMULATE).getAmount()==1000,"Active source did not supply");
            setting.set(false);setting.clearCache();
            for(var action:FluidAction.values()){
                h.assertTrue(cached.drain(1000,action).isEmpty(),"Cached disabled source still supplied fluid");
                h.assertTrue(cached.drain(new FluidStack(Fluids.WATER,1000),action).isEmpty(),"Typed drain bypassed switch");
            }
            setting.set(true);setting.clearCache();
            h.assertTrue(cached.drain(1000,FluidAction.SIMULATE).getAmount()==1000,"Source did not recover");
            h.setBlock(pos,Blocks.AIR);
            h.setBlock(pos,CopperDynamics.CREATIVE_DELIVERY_TANK.get());
            for(var action:FluidAction.values())h.assertTrue(cached.drain(1000,action).isEmpty(),"Removed source supplied fluid after replacement");
        }finally{setting.set(before);setting.clearCache();}
        h.succeed();
    }
}
