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
    @GameTest(template="empty") public static void filledAndEmptyContainersChooseTransferWithoutSneaking(GameTestHelper h){
        var pos=new BlockPos(3,1,3);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;var port=pos.west();
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(port)),net.minecraft.core.Direction.WEST,h.absolutePos(port),false);
        for(boolean sneak:new boolean[]{false,true})for(var item:java.util.List.of(net.minecraft.world.item.Items.WATER_BUCKET,dev.ccd.CopperDynamics.COPPER_BUCKET.get(),dev.ccd.CopperDynamics.BRASS_BUCKET.get())){
            be.tank.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);player.setShiftKeyDown(item==net.minecraft.world.item.Items.WATER_BUCKET&&sneak);
            var filled=new ItemStack(item);
            if(item!=net.minecraft.world.item.Items.WATER_BUCKET)filled.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            player.setItemInHand(hand,filled);
            h.assertTrue(h.getBlockState(port).useItemOn(filled,h.getLevel(),player,hand,hit).consumesAction()&&be.tank.getFluidAmount()==1000,"Filled container did not insert, sneak="+sneak);
            player.setShiftKeyDown(sneak);
            var empty=player.getItemInHand(hand);
            h.assertTrue(h.getBlockState(port).useItemOn(empty,h.getLevel(),player,hand,hit).consumesAction()&&be.tank.isEmpty(),"Empty container did not extract, sneak="+sneak);
        }h.succeed();
    }
    @GameTest(template="empty") public static void cancelledWrenchPickupKeepsVaultAndAllowsRetry(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);be.tank.fill(new FluidStack(Fluids.WATER,4321),FluidAction.EXECUTE);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(true);player.getInventory().clearContent();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;var wrench=com.simibubi.create.AllItems.WRENCH.asStack();player.setItemInHand(hand,wrench);
        var shell=h.absolutePos(pos.east());
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(shell),net.minecraft.core.Direction.EAST,shell,false);
        var context=new net.minecraft.world.item.context.UseOnContext(h.getLevel(),player,hand,wrench,hit);
        var seen=new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.BreakEvent> cancel=event->{
            if(event.getLevel()==h.getLevel()&&event.getPos().equals(shell)){seen.set(true);event.setCanceled(true);}
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(cancel);
        try{
            block.onSneakWrenched(h.getLevel().getBlockState(shell),context);
            h.assertTrue(seen.get(),"Vault pickup did not post native break event");
            for(var part:FluidSourceVaultBlock.volume(h.absolutePos(pos)))h.assertTrue(h.getLevel().getBlockState(part).is(block),"Cancelled pickup removed a shell part");
            h.assertTrue(be.tank.getFluidAmount()==4321&&!be.creativeRemoval&&!be.dismantling,"Cancelled pickup modified cargo or removal state");
            h.assertTrue(player.getInventory().countItem(block.asItem())==0,"Cancelled pickup granted an item");
        }finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(cancel);}
        block.onSneakWrenched(h.getLevel().getBlockState(shell),context);
        for(var part:FluidSourceVaultBlock.volume(h.absolutePos(pos)))h.assertTrue(h.getLevel().getBlockState(part).isAir(),"Retry left a shell part");
        h.assertTrue(player.getInventory().countItem(block.asItem())==1,"Retry did not return exactly one vault");
        var item=player.getInventory().items.stream().filter(stack->stack.is(block.asItem())).findFirst().orElseThrow();
        h.assertTrue(item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getInt("Amount")==4321,"Retry lost portable fluid progress");
        h.succeed();
    }
    @GameTest(template="empty") public static void stackedBucketsKeepUnusedContainers(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        be.tank.fill(new FluidStack(Fluids.WATER,2000),FluidAction.EXECUTE);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().clearContent();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand,new ItemStack(net.minecraft.world.item.Items.BUCKET,16));
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.west())),net.minecraft.core.Direction.WEST,h.absolutePos(pos.west()),false);
        var result=h.getBlockState(pos.west()).useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit);
        h.assertTrue(result==net.minecraft.world.ItemInteractionResult.SUCCESS,"Vault did not handle bucket filling");
        h.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)&&player.getMainHandItem().getCount()==15,"Unused buckets were lost");
        h.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.WATER_BUCKET)==1&&be.tank.getFluidAmount()==1000,"Filled bucket or source volume is incorrect");
        h.succeed();
    }
    @GameTest(template="empty") public static void creativeVaultExchangeKeepsHeldContainer(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
        player.getAbilities().instabuild=true;
        player.getInventory().clearContent();player.setShiftKeyDown(true);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand,new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.west())),net.minecraft.core.Direction.WEST,h.absolutePos(pos.west()),false);
        h.getBlockState(pos.west()).useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit);
        h.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.WATER_BUCKET)&&be.tank.getFluidAmount()==1000,"Creative pouring consumed its container or did not transfer: held="+player.getMainHandItem()+", amount="+be.tank.getFluidAmount()+", creative="+player.getAbilities().instabuild);
        player.setShiftKeyDown(false);player.setItemInHand(hand,new ItemStack(net.minecraft.world.item.Items.BUCKET,16));
        h.getBlockState(pos.west()).useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit);
        h.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET)&&player.getMainHandItem().getCount()==16&&be.tank.isEmpty(),"Creative filling changed its held stack or did not transfer");
        h.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.WATER_BUCKET)==0,"Creative filling created an extra item");
        h.succeed();
    }
    @GameTest(template="empty") public static void rejectedVaultTransferUsesDefaultInteraction(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        be.tank.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(true);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand,new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET));
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.west())),net.minecraft.core.Direction.WEST,h.absolutePos(pos.west()),false);
        var result=h.getBlockState(pos.west()).useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit);
        h.assertTrue(result==net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,"Rejected transfer did not allow default interaction");
        h.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.LAVA_BUCKET)&&be.tank.getFluidAmount()==1000&&be.tank.getFluid().getFluid()==Fluids.WATER,"Rejected transfer changed cargo");
        player.setItemInHand(hand,com.simibubi.create.AllItems.WRENCH.asStack());
        h.assertTrue(h.getBlockState(pos.west()).useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit)==net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,"Vault swallowed wrench interaction");
        h.succeed();
    }
    @GameTest(template="empty") public static void vaultShellCannotBePlacedInsideEntity(GameTestHelper h){
        var pos=new BlockPos(3,1,3);h.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.STONE);
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,pos.east().above());cow.setNoAi(true);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var away=net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.offset(-3,0,-3)));player.setPos(away.x,away.y,away.z);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;var stack=new ItemStack(CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get());player.setItemInHand(hand,stack);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.below())),net.minecraft.core.Direction.UP,h.absolutePos(pos.below()),false);
        var context=new net.minecraft.world.item.context.BlockPlaceContext(player,hand,stack,hit);
        h.assertTrue(!CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get().place(context).consumesAction(),"Vault shell intersected an entity");
        h.assertTrue(stack.getCount()==1,"Rejected placement consumed the item");
        for(var part:FluidSourceVaultBlock.volume(h.absolutePos(pos)))h.assertTrue(h.getLevel().getBlockState(part).isAir(),"Rejected placement left part of the structure");
        cow.discard();
        h.assertTrue(CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get().place(context).consumesAction(),"Unobstructed fixture could not be placed");
        h.succeed();
    }
    @GameTest(template="empty") public static void vaultRejectsNonBottomlessFluids(GameTestHelper h){
        var pos=new BlockPos(2,1,2);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),h.absolutePos(pos),h.getBlockState(pos),null,new ItemStack(block));
        var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);
        var potion=com.simibubi.create.content.fluids.potion.PotionFluid.of(1000,
            new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.SWIFTNESS),
            com.simibubi.create.content.fluids.potion.PotionFluid.BottleType.REGULAR);
        h.assertTrue(!FluidSourceVaultBlockEntity.eligible(potion.getFluid()),"Fixture unexpectedly allows infinite potion");
        h.assertTrue(!be.tank.isFluidValid(0,potion),"Invalid fluid advertised as accepted");
        h.assertTrue(be.tank.fill(potion,FluidAction.SIMULATE)==0&&be.tank.fill(potion,FluidAction.EXECUTE)==0&&be.tank.isEmpty(),"Non-bottomless fluid entered vault");
        h.assertTrue(be.tank.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE)==1000,"Allowed water was rejected");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=160) public static void preexistingSupplyBoxesFillNewVaultShell(GameTestHelper h){
        var root=new BlockPos(3,2,3);var absolute=h.absolutePos(root);
        var sides=new java.util.ArrayList<BlockPos>();
        for(int x=-1;x<=1;x++)for(int y=0;y<3;y++) {
            sides.add(root.offset(x,y,-2));sides.add(root.offset(x,y,2));
        }
        for(int z=-1;z<=1;z++)for(int y=0;y<3;y++) {
            sides.add(root.offset(-2,y,z));sides.add(root.offset(2,y,z));
        }
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            sides.add(root.offset(x,-1,z));sides.add(root.offset(x,3,z));
        }
        for(var pos:sides)h.setBlock(pos,CopperDynamics.COPPER_WATER_SUPPLY.get());
        // Pre-cache a shell lookup while the structure is still incomplete, as happens
        // during the 27 placement notifications received by already-running supply boxes.
        h.runAfterDelay(25,()->{
            var shell=absolute.offset(-1,0,0);
            var cache=net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(
                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.getLevel(),shell,net.minecraft.core.Direction.WEST);
            var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(shell,block.defaultBlockState().setValue(FluidSourceVaultBlock.X,0),3);
            h.assertTrue(cache.getCapability()==null,"Incomplete structure exposed inventory");
            h.setBlock(root,block);block.setPlacedBy(h.getLevel(),absolute,h.getBlockState(root),null,new ItemStack(block));
            h.assertTrue(cache.getCapability()!=null,"Completed structure left cached shell unavailable");
            h.runAfterDelay(30,()->{
                var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(root);
                h.assertTrue(be.tank.getFluidAmount()>0&&be.tank.getFluid().getFluid()==Fluids.WATER,"Preexisting surrounding supply boxes did not fill vault");
                h.succeed();
            });
        });
    }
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
