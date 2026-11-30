package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class PortableContainerInteractionTests {
    @GameTest(template="empty") public static void portableTanksUseContentsAtBothHatchesAndOrdinaryStorage(GameTestHelper h){
        var pos=new BlockPos(3,2,3);var storage=pos.north();
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for(var block:java.util.List.of(CopperDynamics.FLUID_HATCH.get(),CopperDynamics.SMART_FLUID_HATCH.get(),com.simibubi.create.AllBlocks.FLUID_TANK.get())){
            h.setBlock(storage,com.simibubi.create.AllBlocks.FLUID_TANK.get());
            h.setBlock(pos,block.defaultBlockState().hasProperty(FluidHatchBlock.FACING)?block.defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.NORTH):block.defaultBlockState());
            var target=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,h.absolutePos(block instanceof FluidHatchBlock?storage:pos),null);
            for(var item:java.util.List.of(CopperDynamics.COPPER_BUCKET.get(),CopperDynamics.BRASS_BUCKET.get()))for(boolean sneak:new boolean[]{false,true}){
                target.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);player.setShiftKeyDown(false);
                var stack=new ItemStack(item);stack.getCapability(Capabilities.FluidHandler.ITEM).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
                player.setItemInHand(InteractionHand.MAIN_HAND,stack);
                var hit=new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),Direction.SOUTH,h.absolutePos(pos),false);
                h.assertTrue(item.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Filled tank insertion failed");
                h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).isEmpty()&&target.getFluidInTank(0).getAmount()==1000,"Filled tank chose extraction");
                player.setShiftKeyDown(sneak);
                h.assertTrue(item.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Empty tank extraction failed");
                h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).getAmount()==1000&&target.getFluidInTank(0).isEmpty(),"Empty tank chose insertion");
                target.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);player.setShiftKeyDown(true);
                h.assertTrue(item.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Sneaking partial tank did not extract more");
                h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).getAmount()==2000&&target.getFluidInTank(0).isEmpty(),"Sneaking inserted instead of topping up");
            }
            h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);h.setBlock(storage,net.minecraft.world.level.block.Blocks.AIR);
        }h.succeed();
    }
}
