package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.ItemStack;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidSourceVaultTests {
    @GameTest(template="empty") public static void blockedVaultPlacementLeavesWorldAndItemUntouched(GameTestHelper h){
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var pos=new BlockPos(2,1,2);h.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(pos.east().above(),net.minecraft.world.level.block.Blocks.STONE);
        var stack=new ItemStack(CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get());player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.below())),net.minecraft.core.Direction.UP,h.absolutePos(pos.below()),false);
        var context=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,stack,hit);
        h.assertTrue(!CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get().place(context).consumesAction(),"Blocked volume accepted");
        h.assertTrue(stack.getCount()==1&&h.getBlockState(pos).isAir()&&h.getBlockState(pos.east().above()).is(net.minecraft.world.level.block.Blocks.STONE),"Failed placement modified world or item");h.succeed();
    }
    @GameTest(template="empty") public static void vaultActivationAndPortableProgress(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);int goal=FluidSourceVaultBlockEntity.threshold();
        for(var part:FluidSourceVaultBlock.volume(h.absolutePos(pos)))
            h.assertTrue(block.getInformationSource(h.getLevel(),part,h.getLevel().getBlockState(part)).equals(h.absolutePos(pos)),"Goggles did not resolve shell to controller");
        h.assertTrue(be.tank.fill(new FluidStack(Fluids.WATER,1234),FluidAction.EXECUTE)==1234,"Fill failed");
        var progress=be.portable();
        h.assertTrue(be.tank.drain(234,FluidAction.EXECUTE).getAmount()==234&&be.tank.getFluidAmount()==1000,"Finite drain did not reduce progress");
        be.restore(progress.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag());
        h.assertTrue(be.tank.getFluidAmount()==1234,"Portable progress lost");
        h.assertTrue(be.tank.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE)==0,"Mixed fluids accepted");
        be.tank.fill(new FluidStack(Fluids.WATER,goal),FluidAction.EXECUTE);
        h.assertTrue(be.tank.drain(goal,FluidAction.EXECUTE).getAmount()==goal&&be.tank.getFluidAmount()==goal,"Infinite source consumed");
        h.getLevel().destroyBlock(h.absolutePos(pos.east()),true);
        for(var part:FluidSourceVaultBlock.volume(h.absolutePos(pos)))h.assertTrue(h.getLevel().getBlockState(part).isAir(),"Structure remains");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(4));
        h.assertTrue(drops.size()==1&&drops.getFirst().getItem().is(block.asItem()),"Expected exactly one portable device");
        var portable=drops.getFirst().getItem().copy();drops.forEach(net.minecraft.world.entity.Entity::discard);
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,portable);
        var restored=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        h.assertTrue(restored.tank.drain(goal,FluidAction.EXECUTE).getAmount()==goal&&restored.tank.getFluidAmount()==goal,"Replaced source lost infinite state");h.succeed();
    }
}
