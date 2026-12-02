package dev.ccd.gametest;

import com.simibubi.create.AllBlocks;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FaucetBlock;
import dev.ccd.content.SmartFaucetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class SmartFaucetBatchTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void oneCycleFillsAsManyBottlesAsFluidAllows(GameTestHelper h) {
        batch(h,1375,false,3,5,125);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void batchStopsWhenInputRunsOut(GameTestHelper h) {
        batch(h,3000,false,0,8,1000);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rejectedBatchDoesNotConsumeFluidOrItems(GameTestHelper h) {
        batch(h,3000,true,8,0,3000);
    }
    private static void batch(GameTestHelper h,int supply,boolean reject,int expectedBottles,int expectedPotions,int expectedFluid) {
        var pos=new BlockPos(2,3,2);
        h.setBlock(pos,CopperDynamics.SMART_FAUCET.get().defaultBlockState()
            .setValue(FaucetBlock.FACING,Direction.SOUTH).setValue(FaucetBlock.OPEN,true));
        h.setBlock(pos.north(),AllBlocks.FLUID_TANK.getDefaultState());
        h.setBlock(pos.below(2),AllBlocks.DEPOT.getDefaultState());
        h.runAfterDelay(5,()->{
            var tank=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(pos.north());
            tank.getTankInventory().setFluid(new FluidStack(Fluids.WATER,supply));
            if(reject){
                var faucet=(SmartFaucetBlockEntity)h.getBlockEntity(pos);
                faucet.setOutputMode(true);
                faucet.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.DIAMOND));
            }
            var inv=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,h.absolutePos(pos.below(2)),Direction.UP);
            inv.insertItem(0,new ItemStack(Items.GLASS_BOTTLE,8),false);
        });
        h.runAfterDelay(40,()->{
            var tank=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(pos.north());
            h.assertTrue(tank.getTankInventory().getFluidAmount()==expectedFluid,"Batch fluid accounting failed: "+tank.getTankInventory().getFluidAmount());
            var inv=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,h.absolutePos(pos.below(2)),Direction.UP);
            int bottles=0,potions=0;
            for(int slot=0;slot<inv.getSlots();slot++){
                var item=inv.getStackInSlot(slot);
                if(item.is(Items.GLASS_BOTTLE))bottles+=item.getCount();
                if(item.is(Items.POTION))potions+=item.getCount();
                h.assertTrue(item.getCount()<=item.getMaxStackSize(),"Batch created oversized output stack");
            }
            h.assertTrue(bottles==expectedBottles&&potions==expectedPotions,"Batch item accounting failed: bottles="+bottles+", potions="+potions);
            h.succeed();
        });
    }
}
