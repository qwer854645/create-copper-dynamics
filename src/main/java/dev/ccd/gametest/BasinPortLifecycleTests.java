package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.FluidBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class BasinPortLifecycleTests {
    @GameTest(template="empty") public static void cachedBasinPortsStopOnDisableAndRemoval(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_BASIN.get());
        var basin=(FluidBasinBlockEntity)h.getBlockEntity(pos);
        var items=basin.items();var fluids=basin.fluids();var water=new FluidStack(Fluids.WATER,1000);
        items.setStackInSlot(0,new ItemStack(Items.IRON_INGOT,3));
        h.assertTrue(fluids.fill(water,FluidAction.EXECUTE)==1000,"Basin fixture could not fill");
        var sample=items.getStackInSlot(0);sample.setCount(1);
        h.assertTrue(items.getStackInSlot(0).getCount()==3,"Basin query leaked mutable item inventory");
        var setting=CCDFeatures.CONTENT.get("fluid_basin");boolean before=setting.get();
        try{
            setting.set(false);setting.clearCache();
            for(boolean simulate:new boolean[]{true,false}){
                h.assertTrue(items.insertItem(0,new ItemStack(Items.IRON_INGOT),simulate).getCount()==1,"Disabled basin accepted items");
                h.assertTrue(items.extractItem(0,1,simulate).isEmpty(),"Disabled basin released items");
            }
            items.setStackInSlot(0,ItemStack.EMPTY);
            for(var action:FluidAction.values())h.assertTrue(fluids.fill(water,action)==0&&fluids.drain(500,action).isEmpty(),"Disabled basin transferred fluid");
            setting.set(true);setting.clearCache();
            int amount=0;for(int slot=0;slot<fluids.getTanks();slot++)amount+=fluids.getFluidInTank(slot).getAmount();
            h.assertTrue(items.getStackInSlot(0).getCount()==3&&amount==1000,"Disabled basin lost cargo: items="+items.getStackInSlot(0)+", fluid="+amount);
            h.setBlock(pos,Blocks.AIR);h.setBlock(pos,CopperDynamics.FLUID_BASIN.get());
            h.assertTrue(items.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1&&items.extractItem(0,1,false).isEmpty(),"Removed basin item interface remained usable");
            h.assertTrue(fluids.fill(water,FluidAction.EXECUTE)==0,"Removed basin fluid interface remained usable");
        }finally{setting.set(before);setting.clearCache();}h.succeed();
    }
}
