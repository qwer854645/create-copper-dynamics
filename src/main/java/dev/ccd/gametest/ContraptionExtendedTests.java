package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import com.simibubi.create.content.contraptions.*;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ContraptionExtendedTests {
    @GameTest(template="empty") public static void repeatedSidewaysDisassemblyDoesNotReplayTankContents(GameTestHelper h){
        try{
            for(var block:java.util.List.of(CopperDynamics.SMART_FLUID_TANK.get(),CopperDynamics.HORIZONTAL_SMART_TANK.get())){
                var pos=new BlockPos(3,4,3);var absolute=h.absolutePos(pos);h.setBlock(pos,block);
                var original=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);
                original.inventory.fill(new FluidStack(Fluids.WATER,4000),FluidAction.EXECUTE);
                var contraption=new BearingContraption(false,Direction.UP);
                h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Tank capture failed");
                contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                var transform=new StructureTransform(absolute,Direction.Axis.Z,Rotation.CLOCKWISE_90,Mirror.NONE);
                restored.addBlocksToWorld(h.getLevel(),transform);
                var landed=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);
                h.assertTrue(landed.inventory.drain(new FluidStack(Fluids.WATER,1500),FluidAction.EXECUTE).getAmount()==1500,"Landed water missing");
                h.assertTrue(landed.inventory.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE)==1000,"Landed inventory could not be edited");
                restored.addBlocksToWorld(h.getLevel(),transform);
                h.assertTrue(landed.inventory.drain(new FluidStack(Fluids.WATER,10000),FluidAction.SIMULATE).getAmount()==2500,"Repeated landing recreated withdrawn water");
                h.assertTrue(landed.inventory.drain(new FluidStack(Fluids.LAVA,10000),FluidAction.SIMULATE).getAmount()==1000,"Repeated landing overwrote new fluid");
                h.getLevel().removeBlockEntity(absolute);h.setBlock(pos,Blocks.AIR);
            }
            h.succeed();
        }catch(AssemblyException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty",timeoutTicks=120) public static void partialSidewaysLandingUsesRemainingTankCapacity(GameTestHelper h){
        var pos=new BlockPos(3,4,3);h.setBlock(pos,CopperDynamics.SMART_FLUID_TANK.get());h.setBlock(pos.above(),CopperDynamics.SMART_FLUID_TANK.get());
        h.runAfterDelay(10,()->{
            try{
                var absolute=h.absolutePos(pos);var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);tank.inventory.fill(new FluidStack(Fluids.WATER,6000),FluidAction.EXECUTE);
                var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Partial capture failed");
                contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                var transform=new StructureTransform(absolute,Direction.Axis.Z,Rotation.CLOCKWISE_90,Mirror.NONE);
                var blocked=transform.apply(new BlockPos(0,1,0));h.getLevel().setBlock(blocked,Blocks.BEDROCK.defaultBlockState(),3);
                restored.addBlocksToWorld(h.getLevel(),transform);
                h.runAfterDelay(10,()->{
                    long amount=0;var roots=new java.util.HashSet<BlockPos>();
                    for(var info:restored.getBlocks().values())if(h.getLevel().getBlockEntity(transform.apply(info.pos())) instanceof SmartFluidTankBlockEntity member&&roots.add(member.getController()))amount+=member.inventory.amount();
                    h.assertTrue(amount==6000,"Partial landing lost cargo that fits remaining tank: "+amount);
                    h.assertTrue(h.getLevel().getBlockState(blocked).is(Blocks.BEDROCK),"Partial landing replaced obstruction");h.succeed();
                });
            }catch(AssemblyException e){throw new RuntimeException(e);}
        });
    }
    @GameTest(template="empty") public static void blockedTankLandingDoesNotDuplicateMountedContents(GameTestHelper h){
        try{
            var pos=new BlockPos(3,4,3);var absolute=h.absolutePos(pos);
            h.setBlock(pos,CopperDynamics.SMART_FLUID_TANK.get());
            var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);tank.inventory.fill(new FluidStack(Fluids.WATER,4000),FluidAction.EXECUTE);
            var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Capture failed");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            h.setBlock(pos,Blocks.BEDROCK);
            restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Z,Rotation.CLOCKWISE_90,Mirror.NONE));
            h.assertTrue(h.getBlockState(pos).is(Blocks.BEDROCK),"Native landing overwrote obstruction");
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(absolute).inflate(2));
            h.assertTrue(drops.size()==1&&drops.getFirst().getItem().is(CopperDynamics.SMART_FLUID_TANK_ITEM.get()),"Blocked landing duplicated or omitted native tank drop");h.succeed();
        }catch(AssemblyException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty") public static void mountedFluidSyncOnlyMarksExecutedChanges(GameTestHelper h){
        var storage=new dev.ccd.logistics.SmartTankMountedStorage(16000,8,java.util.List.of(new FluidStack(Fluids.WATER,5000)));
        h.assertTrue(!storage.isDirty(),"Fresh mounted storage dirty");
        storage.drain(1000,FluidAction.SIMULATE);storage.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.SIMULATE);
        h.assertTrue(!storage.isDirty(),"Simulation scheduled fluid sync");
        storage.drain(1000,FluidAction.EXECUTE);h.assertTrue(storage.isDirty(),"Drain did not schedule sync");storage.markClean();
        storage.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE);h.assertTrue(storage.isDirty(),"Fill did not schedule sync");
        h.assertTrue(storage.getFluidInTank(0).getAmount()==4000&&storage.getFluidInTank(1).getAmount()==1000,"Simulation changed contents");h.succeed();
    }
    @GameTest(template="empty") public static void packagerHeldMixedParcelSurvivesStructureReload(GameTestHelper h){
        try{
            var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);h.setBlock(pos,CopperDynamics.FLUID_PACKAGER.get());
            var items=new net.neoforged.neoforge.items.ItemStackHandler(9);items.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var parcel=CompositePackageItem.containing(items,java.util.List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000)));
            com.simibubi.create.content.logistics.box.PackageItem.addAddress(parcel,"Moving");
            com.simibubi.create.content.logistics.box.PackageItem.setOrder(parcel,4001,0,true,0,true,null);
            ((FluidPackagerBlockEntity)h.getBlockEntity(pos)).heldBox=parcel.copy();
            var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Packager capture failed");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Y,Rotation.CLOCKWISE_90,Mirror.NONE));
            var actual=(FluidPackagerBlockEntity)h.getBlockEntity(pos);
            h.assertTrue(ItemStack.matches(parcel,actual.heldBox),"Moving packager changed parcel cargo, address or order");h.succeed();
        }catch(AssemblyException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty",timeoutTicks=180) public static void largeSmartTanksSurviveSidewaysDisassembly(GameTestHelper h){
        var bases=java.util.List.of(new BlockPos(3,4,3),new BlockPos(10,4,3));
        for(int n=0;n<2;n++)for(int x=0;x<2;x++)for(int y=0;y<3;y++)for(int z=0;z<2;z++){
            var offset=n==0?new BlockPos(x,y,z):new BlockPos(y,x,z);
            h.setBlock(bases.get(n).offset(offset),n==0?CopperDynamics.SMART_FLUID_TANK.get():CopperDynamics.HORIZONTAL_SMART_TANK.get());
        }
        h.runAfterDelay(10,()->{
            try{
                for(int n=0;n<2;n++){
                    var absolute=h.absolutePos(bases.get(n));var tank=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(absolute);
                    h.assertTrue(tank.inventory.fill(new FluidStack(Fluids.WATER,50000),FluidAction.EXECUTE)==50000,"Large tank did not form");
                    h.assertTrue(tank.inventory.fill(new FluidStack(Fluids.LAVA,20000),FluidAction.EXECUTE)==20000,"Large tank lava missing");
                    var contraption=new BearingContraption(false,Direction.UP);
                    h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Large tank capture failed");
                    h.assertTrue(contraption.getBlocks().size()==12,"Large tank captured partial structure");
                    contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                    var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                    restored.getStorage().getFluids().drain(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
                    var transform=new StructureTransform(absolute,Direction.Axis.Z,Rotation.CLOCKWISE_90,Mirror.NONE);
                    // The empty template's boundary contains barriers; clear the rotated
                    // destination so this tests tank recovery rather than collision drops.
                    for(var info:restored.getBlocks().values())h.getLevel().setBlock(transform.apply(info.pos()),Blocks.AIR.defaultBlockState(),3);
                    restored.addBlocksToWorld(h.getLevel(),transform);
                    final int index=n;
                    h.runAfterDelay(15,()->{
                        long water=0,lava=0;var seen=new java.util.HashSet<BlockPos>();
                        for(var info:restored.getBlocks().values()){
                            var member=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(transform.apply(info.pos()));
                            h.assertTrue(member!=null,"Sideways member disappeared: "+index+" local="+info.pos()+" target="+transform.apply(info.pos())+" state="+h.getLevel().getBlockState(transform.apply(info.pos())));
                            if(!seen.add(member.getController()))continue;
                            for(int slot=0;slot<member.inventory.getTanks();slot++){
                                var f=member.inventory.getFluidInTank(slot);if(f.getFluid()==Fluids.WATER)water+=f.getAmount();if(f.getFluid()==Fluids.LAVA)lava+=f.getAmount();
                            }
                        }
                        h.assertTrue(water==49000&&lava==20000,"Sideways tank lost contents: "+index+" "+water+"/"+lava);
                        if(index==1)h.succeed();
                    });
                }
            }catch(AssemblyException e){throw new RuntimeException(e);}
        });
    }
    @GameTest(template="empty") public static void attachedGaugeKeepsFluidFilterAfterNativeCapture(GameTestHelper h){
        try{
            var support=new BlockPos(3,3,3);var pos=support.above();h.setBlock(support,Blocks.IRON_BLOCK);
            h.setBlock(pos,CopperDynamics.FLUID_GAUGE.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            var gauge=(FluidGaugeBlockEntity)h.getBlockEntity(pos);var slot=com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.TOP_LEFT;
            var panel=gauge.panels.get(slot);panel.active=true;
            var potion=com.simibubi.create.content.fluids.potion.PotionFluid.of(1,new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.LONG_SWIFTNESS),com.simibubi.create.content.fluids.potion.PotionFluid.BottleType.REGULAR);
            panel.setFilter(FluidStockItem.of(potion));panel.count=3250;panel.network=java.util.UUID.randomUUID();
            var network=panel.network;
            var contraption=new BearingContraption(false,Direction.UP);
            h.assertTrue(contraption.assemble(h.getLevel(),h.absolutePos(support.below())),"Support capture failed");
            h.assertTrue(contraption.getBlocks().size()==2,"Attached gauge was not captured");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            var transform=new StructureTransform(h.absolutePos(support),Direction.Axis.Y,Rotation.CLOCKWISE_90,Mirror.NONE);
            restored.addBlocksToWorld(h.getLevel(),transform);
            var actual=(FluidGaugeBlockEntity)h.getBlockEntity(pos);var next=actual.panels.get(slot);
            h.assertTrue(next.active&&next.count==3250&&network.equals(next.network)&&FluidStack.isSameFluidSameComponents(FluidStockItem.fluid(next.getFilter()),potion),"Gauge configuration lost");h.succeed();
        }catch(AssemblyException e){throw new RuntimeException(e);}
    }
}
