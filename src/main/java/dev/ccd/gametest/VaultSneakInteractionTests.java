package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.compat.VaultContainerInteraction;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class VaultSneakInteractionTests {
    @GameTest(template="empty") public static void sneakingBucketUsesPortAndConsumesRejectedInteractions(GameTestHelper h){
        var root=h.absolutePos(new BlockPos(3,2,3));var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.getLevel().setBlock(root,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
        var player=h.makeMockPlayer(GameType.SURVIVAL);player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
        var port=root.west();var hit=new BlockHitResult(Vec3.atCenterOf(port),Direction.WEST,port,false);
        var event=new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,port,hit);
        VaultContainerInteraction.use(event);
        var owner=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);
        h.assertTrue(event.isCanceled()&&owner.tank.getFluidAmount()==1000&&player.getMainHandItem().is(Items.BUCKET),"Sneaking bucket did not insert through event path");
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.LAVA_BUCKET));
        var rejected=new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,port,hit);
        VaultContainerInteraction.use(rejected);
        h.assertTrue(rejected.isCanceled()&&player.getMainHandItem().is(Items.LAVA_BUCKET)&&owner.tank.getFluidAmount()==1000,"Rejected fluid fell through or changed cargo");
        var nonPort=root.above();var blocked=new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,nonPort,new BlockHitResult(Vec3.atCenterOf(nonPort),Direction.UP,nonPort,false));
        VaultContainerInteraction.use(blocked);
        h.assertTrue(blocked.isCanceled()&&owner.tank.getFluidAmount()==1000,"Non-port allowed bucket placement or transfer");
        player.setItemInHand(InteractionHand.MAIN_HAND,com.simibubi.create.AllItems.WRENCH.asStack());
        var wrench=new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,port,hit);VaultContainerInteraction.use(wrench);
        h.assertTrue(!wrench.isCanceled(),"Container handler swallowed wrench pickup");h.succeed();
    }
}
