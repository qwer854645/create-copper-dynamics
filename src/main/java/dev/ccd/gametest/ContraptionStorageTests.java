package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import com.simibubi.create.content.contraptions.*;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ContraptionStorageTests {
    @GameTest(template="empty") public static void smartFaucetFilterAndModeSurviveRotation(GameTestHelper h){
        try{
            var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);h.setBlock(pos,CopperDynamics.SMART_FAUCET.get());
            var original=h.getBlockEntity(pos);
            var tag=original.saveWithFullMetadata(h.getLevel().registryAccess());tag.putBoolean("FilterOutput",true);
            original.loadWithComponents(tag,h.getLevel().registryAccess());
            var filter=com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour.get(h.getLevel(),absolute,com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE);
            h.assertTrue(filter!=null,"Missing filter behaviour");filter.setFilter(new ItemStack(net.minecraft.world.item.Items.DIAMOND));
            var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Faucet capture failed");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Y,Rotation.CLOCKWISE_90,Mirror.NONE));
            var actual=h.getBlockEntity(pos);var actualFilter=com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour.get(h.getLevel(),absolute,com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE);
            h.assertTrue(actual.saveWithFullMetadata(h.getLevel().registryAccess()).getBoolean("FilterOutput")&&actualFilter.getFilter().is(net.minecraft.world.item.Items.DIAMOND),"Filter or mode lost after rotation");h.succeed();
        }catch(AssemblyException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty") public static void loadedDevicesRetainPotionComponentsAfterRelocation(GameTestHelper h){
        var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);
        var potion=com.simibubi.create.content.fluids.potion.PotionFluid.of(750,new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.LONG_SWIFTNESS),com.simibubi.create.content.fluids.potion.PotionFluid.BottleType.REGULAR);
        try{
            for(var block:java.util.List.of(CopperDynamics.BUFFER_PUMP.get(),CopperDynamics.FLUID_ATOMIZER.get(),CopperDynamics.FLUID_BASIN.get(),CopperDynamics.COPPER_COLLECTION_GRATE.get())){
                h.setBlock(pos,block);
                var handler=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,absolute,null);
                h.assertTrue(handler!=null&&handler.fill(potion,FluidAction.EXECUTE)==750,"Fixture did not hold potion: "+block);
                var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Loaded capture failed");
                contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Y,Rotation.CLOCKWISE_90,Mirror.NONE));
                var actual=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,absolute,null);
                int total=0;
                for(int i=0;actual!=null&&i<actual.getTanks();i++){var f=actual.getFluidInTank(i);if(!f.isEmpty()){h.assertTrue(FluidStack.isSameFluidSameComponents(f,potion),"Potion identity changed: "+block);total+=f.getAmount();}}
                h.assertTrue(total==750,"Relocation changed stored amount: "+block+" "+total);
                h.getLevel().removeBlockEntity(absolute);h.setBlock(pos,Blocks.AIR);
            }h.succeed();
        }catch(AssemblyException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void vaultFrameTransformsPreserveRootForEveryAxis(GameTestHelper h){
        var origin=new BlockPos(6,6,6);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        for(var axis:Direction.Axis.values())for(var rotation:Rotation.values())for(var mirror:Mirror.values()){
            var transform=new StructureTransform(new BlockPos(2,3,4),axis,rotation,mirror);
            var root=transform.apply(origin);
            for(var part:FluidSourceVaultBlock.volume(origin)){
                var state=block.defaultBlockState().setValue(FluidSourceVaultBlock.X,part.getX()-origin.getX()+1).setValue(FluidSourceVaultBlock.Y,part.getY()-origin.getY()).setValue(FluidSourceVaultBlock.Z,part.getZ()-origin.getZ()+1);
                var next=transform.apply(state);
                h.assertTrue(FluidSourceVaultBlock.root(transform.apply(part),next).equals(root),"Vault root lost: "+axis+"/"+rotation+"/"+mirror);
            }
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=160) public static void multiblockTanksRotateWithMountedContents(GameTestHelper h){
        var pos=new BlockPos(3,3,3);
        var blocks=java.util.List.of(CopperDynamics.SMART_FLUID_TANK.get(),CopperDynamics.HORIZONTAL_SMART_TANK.get());
        for(int n=0;n<blocks.size();n++){
            var block=blocks.get(n);var base=pos.offset(n*5,0,0);
            h.setBlock(base,block);h.setBlock(base.relative(n==0?Direction.UP:Direction.EAST),block);
        }
        h.runAfterDelay(10,()->{
            try{
                for(int n=0;n<blocks.size();n++){
                    var base=pos.offset(n*5,0,0);var absolute=h.absolutePos(base);
                    var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(base);
                    h.assertTrue(tank.inventory.fill(new FluidStack(Fluids.WATER,10000),FluidAction.EXECUTE)==10000,"Multiblock capacity missing");
                    tank.inventory.fill(new FluidStack(Fluids.LAVA,2000),FluidAction.EXECUTE);
                    var contraption=new BearingContraption(false,Direction.UP);
                    h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Multiblock capture failed");
                    h.assertTrue(contraption.getBlocks().size()==2,"Multiblock member not captured");
                    contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                    var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                    var fluids=restored.getStorage().getFluids();
                    h.assertTrue(fluids.drain(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE).getAmount()==1000,"Mounted multiblock not shared");
                    var transform=new StructureTransform(absolute,Direction.Axis.Y,Rotation.CLOCKWISE_90,Mirror.NONE);
                    restored.addBlocksToWorld(h.getLevel(),transform);
                    final int index=n;
                    h.runAfterDelay(10,()->{
                        long water=0,lava=0;var seen=new java.util.HashSet<BlockPos>();
                        for(var info:restored.getBlocks().values()){
                            var member=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(transform.apply(info.pos()));
                            h.assertTrue(member!=null,"Rotated member missing");
                            if(!seen.add(member.getController()))continue;
                            for(int i=0;i<member.inventory.getTanks();i++){var f=member.inventory.getFluidInTank(i);if(f.getFluid()==Fluids.WATER)water+=f.getAmount();if(f.getFluid()==Fluids.LAVA)lava+=f.getAmount();}
                        }
                        h.assertTrue(water==9000&&lava==2000,"Rotated multiblock totals changed: "+index+" "+water+"/"+lava);
                        if(index==1)h.succeed();
                    });
                }
            }catch(AssemblyException error){throw new RuntimeException(error);}
        });
    }
    @GameTest(template="empty") public static void smartTankNativeAssemblyStorageAndRestore(GameTestHelper h){
        try{
            var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);h.setBlock(pos,CopperDynamics.SMART_FLUID_TANK.get());
            var be=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);
            be.inventory.fill(new FluidStack(Fluids.WATER,2000),FluidAction.EXECUTE);be.inventory.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE);
            var contraption=new BearingContraption(false,Direction.UP);h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Tank capture failed");
            contraption.getStorage().initialize();contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
            var manager=restored.getStorage();
            var method=manager.getClass().getMethod("getFluids");
            var fluids=(net.neoforged.neoforge.fluids.capability.IFluidHandler)method.invoke(manager);
            h.assertTrue(fluids.drain(new FluidStack(Fluids.LAVA,400),FluidAction.EXECUTE).getAmount()==400,"Shared mounted fluid inventory missing");
            restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Y,Rotation.NONE,Mirror.NONE));
            var tank=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);int lava=0,water=0;
            for(int i=0;i<tank.inventory.getTanks();i++){var f=tank.inventory.getFluidInTank(i);if(f.getFluid()==Fluids.LAVA)lava+=f.getAmount();if(f.getFluid()==Fluids.WATER)water+=f.getAmount();}
            h.assertTrue(lava==600&&water==2000,"Native unmount did not restore changed totals");h.succeed();
        }catch(ReflectiveOperationException|AssemblyException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void basinMovingInventoryKeepsFiveSlots(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_BASIN.get());
        var be=(FluidBasinBlockEntity)h.getBlockEntity(pos);
        h.assertTrue(be.getInputInventory().getSlots()==5&&be.getOutputInventory().getSlots()==5,"World basin slot count incorrect");
        be.getInputInventory().setStackInSlot(4,new ItemStack(Items.IRON_INGOT,7));
        be.getOutputInventory().setStackInSlot(4,new ItemStack(Items.GOLD_INGOT,9));
        var info=new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo(BlockPos.ZERO,h.getBlockState(pos),be.saveWithFullMetadata(h.getLevel().registryAccess()));
        var context=new com.simibubi.create.content.contraptions.behaviour.MovementContext(h.getLevel(),info,new BearingContraption(false,Direction.UP));
        var inventories=new com.simibubi.create.content.processing.basin.BasinMovementBehaviour().getOrReadInventory(context);
        h.assertTrue(inventories.get("InputItems").getSlots()==5&&inventories.get("OutputItems").getSlots()==5,"Moving basin changed slot count");
        h.assertTrue(inventories.get("InputItems").getStackInSlot(4).getCount()==7&&inventories.get("OutputItems").getStackInSlot(4).getCount()==9,"Moving basin lost fifth-slot cargo");h.succeed();
    }
    @GameTest(template="empty") public static void allSingleBlockDevicesSurviveNativeCaptureAndPlacement(GameTestHelper h){
        var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);
        try {
            for(var entry:net.minecraft.core.registries.BuiltInRegistries.BLOCK.entrySet()){
                var id=entry.getKey().location();var block=entry.getValue();
                if(!id.getNamespace().equals("ccd")||block instanceof net.minecraft.world.level.block.LiquidBlock||block instanceof FluidSourceVaultBlock)continue;
                h.setBlock(pos,block);
                if(h.getBlockEntity(pos) instanceof FluidGaugeBlockEntity gauge){
                    var panel=gauge.panels.values().iterator().next();panel.active=true;panel.setFilter(FluidStockItem.of(new FluidStack(Fluids.WATER,1)));
                }
                var original=h.getBlockEntity(pos);
                var contraption=new BearingContraption(false,Direction.UP);
                if(!contraption.assemble(h.getLevel(),absolute.below())){
                    h.assertTrue(block instanceof FluidGaugeBlock,"Cannot capture "+id);
                    h.getLevel().removeBlockEntity(absolute);h.setBlock(pos,Blocks.AIR);continue;
                }
                contraption.getStorage().initialize();
                contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
                var restored=Contraption.fromNBT(h.getLevel(),contraption.writeNBT(h.getLevel().registryAccess(),false),false);
                restored.addBlocksToWorld(h.getLevel(),new StructureTransform(absolute,Direction.Axis.Y,Rotation.NONE,Mirror.NONE));
                h.assertTrue(h.getBlockState(pos).is(block),"Cannot restore "+id);
                if(original!=null)h.assertTrue(h.getBlockEntity(pos)!=null&&h.getBlockEntity(pos).getType()==original.getType(),"Entity type changed "+id);
                h.getLevel().removeBlockEntity(absolute);h.setBlock(pos,Blocks.AIR);
            }h.succeed();
        }catch(AssemblyException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty") public static void vaultNativeAssemblyRotationAndDisassembly(GameTestHelper h){
        try {
            var pos=new BlockPos(3,2,3);var absolute=h.absolutePos(pos);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.setBlock(pos,block);block.setPlacedBy(h.getLevel(),absolute,h.getBlockState(pos),null,new ItemStack(block));
            var be=(FluidSourceVaultBlockEntity)h.getBlockEntity(pos);be.tank.fill(new FluidStack(Fluids.WATER,4321),FluidAction.EXECUTE);
            var contraption=new BearingContraption(false,Direction.UP);
            h.assertTrue(contraption.assemble(h.getLevel(),absolute.below()),"Native assembly failed");
            h.assertTrue(contraption.getBlocks().size()==27,"Assembly did not capture entire vault: "+contraption.getBlocks().size());
            contraption.getStorage().initialize();
            contraption.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(absolute).inflate(4));
            h.assertTrue(drops.isEmpty(),"Assembly dropped a second vault item");
            var saved=contraption.writeNBT(h.getLevel().registryAccess(),false);
            var restored=Contraption.fromNBT(h.getLevel(),saved,false);
            var transform=new StructureTransform(absolute,Direction.Axis.X,Rotation.CLOCKWISE_90,Mirror.NONE);
            restored.addBlocksToWorld(h.getLevel(),transform);
            int roots=0;
            for(var info:restored.getBlocks().values()) {
                var destination=transform.apply(info.pos());
                var controller=FluidSourceVaultBlock.controller(h.getLevel(),destination);
                h.assertTrue(controller!=null,"Rotated shell lost controller at "+destination);
                h.assertTrue(controller.tank.getFluidAmount()==4321,"Rotated vault lost fluid");
                if(h.getLevel().getBlockEntity(destination) instanceof FluidSourceVaultBlockEntity)roots++;
            }
            h.assertTrue(roots==1,"Rotation created multiple controllers");h.succeed();
        }catch(com.simibubi.create.content.contraptions.AssemblyException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void mountedSmartTanksPreserveMultipleFluids(GameTestHelper h){
        for(var block:java.util.List.of(CopperDynamics.SMART_FLUID_TANK.get(),CopperDynamics.HORIZONTAL_SMART_TANK.get())){
            var pos=new BlockPos(block==CopperDynamics.SMART_FLUID_TANK.get()?2:5,2,2);h.setBlock(pos,block);
            var be=(SmartFluidTankBlockEntity)h.getBlockEntity(pos);
            be.inventory.fill(new FluidStack(Fluids.WATER,2000),FluidAction.EXECUTE);be.inventory.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE);
            var type=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType.REGISTRY.get(block);
            var storage=type.mount(h.getLevel(),h.getBlockState(pos),h.absolutePos(pos),be);
            h.assertTrue(storage!=null,"Mounted storage missing");
            h.assertTrue(storage.drain(new FluidStack(Fluids.WATER,500),FluidAction.EXECUTE).getAmount()==500,"Moving water drain failed");
            var ops=net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,h.getLevel().registryAccess());
            var tag=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorage.CODEC.encodeStart(ops,storage).getOrThrow();
            var decoded=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorage.CODEC.parse(ops,tag).getOrThrow();
            decoded.unmount(h.getLevel(),h.getBlockState(pos),h.absolutePos(pos),be);
            int water=0,lava=0;for(int i=0;i<be.inventory.getTanks();i++){var fluid=be.inventory.getFluidInTank(i);if(fluid.getFluid()==Fluids.WATER)water+=fluid.getAmount();if(fluid.getFluid()==Fluids.LAVA)lava+=fluid.getAmount();}
            h.assertTrue(water==1500&&lava==1000,"Mounted roundtrip changed fluid totals");
        }h.succeed();
    }
}
