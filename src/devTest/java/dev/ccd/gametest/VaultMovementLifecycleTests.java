package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import com.simibubi.create.content.contraptions.*;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class VaultMovementLifecycleTests {
    @GameTest(template="empty") public static void nativeVaultCannotLeaveHalfBehind(GameTestHelper h) throws AssemblyException {
        var root=h.absolutePos(new BlockPos(4,3,4));var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
        h.getLevel().setBlock(root,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
        var original=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);
        original.tank.fill(new FluidStack(Fluids.WATER,4321),FluidAction.EXECUTE);
        // Start at an outer shell, not the controller. Native attachment must expand the selection.
        var moving=new BearingContraption(false,Direction.UP);
        h.assertTrue(moving.assemble(h.getLevel(),root.east().below()),"Shell assembly failed");
        h.assertTrue(moving.getBlocks().size()==27,"Native selection captured only part of vault");
        h.assertTrue(original.tank.getFluidAmount()==4321,"Failed assembly changed cargo");
        h.succeed();
    }

    @GameTest(template="empty") public static void sableHalfSelectionMovesWholeVaultWithoutDuplicatingCargo(GameTestHelper h) throws Exception {
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
        var move=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class);
        for(boolean moveController:new boolean[]{false,true})for(boolean infinite:new boolean[]{false,true}){
            var root=h.absolutePos(new BlockPos(4,3,4));var destination=root.above(8);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(root,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
            var original=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);
            int amount=infinite?FluidSourceVaultBlockEntity.threshold():4321;
            original.tank.fill(new FluidStack(Fluids.WATER,amount),FluidAction.EXECUTE);var cached=original.tank;
            var selected=FluidSourceVaultBlock.volume(root).stream().filter(p->moveController?p.getX()<=root.getX():p.getX()>root.getX()).toList();
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class)
                .newInstance(root,destination,0,Rotation.NONE,h.getLevel());
            move.invoke(null,h.getLevel(),transform,selected);
            for(var p:FluidSourceVaultBlock.volume(destination))if(!h.getLevel().getBlockState(p).is(block))throw new RuntimeException("Missing moved shell "+p+" = "+h.getLevel().getBlockState(p)+" selectionController="+moveController+" infinite="+infinite);
            for(var p:FluidSourceVaultBlock.volume(destination))if(!FluidSourceVaultBlock.root(p,h.getLevel().getBlockState(p)).equals(destination))throw new RuntimeException("Wrong shell root: "+p+" state="+h.getLevel().getBlockState(p)+" expected="+destination+" actual="+FluidSourceVaultBlock.root(p,h.getLevel().getBlockState(p)));
            h.assertTrue(cached.drain(100,FluidAction.EXECUTE).isEmpty(),"Old or incomplete half supplied fluid");
            int controllers=0;
            for(var source:FluidSourceVaultBlock.volume(root)){
                var pos=source.offset(0,8,0);
                h.assertTrue(h.getLevel().getBlockState(source).isAir(),"Whole-vault move left a shell behind");
                h.assertTrue(h.getLevel().getBlockState(pos).is(block),"Partial selection did not move every shell");
                h.assertTrue(FluidSourceVaultBlock.controller(h.getLevel(),pos)!=null,"Expanded structure lost controller: shell="+pos+", state="+h.getLevel().getBlockState(pos)+", rootBE="+h.getLevel().getBlockEntity(destination));
                h.assertTrue((h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,null)!=null)==FluidSourceVaultBlock.isFluidPort(pos,h.getLevel().getBlockState(pos),null),"Moved structure port mismatch");
                if(h.getLevel().getBlockEntity(pos) instanceof FluidSourceVaultBlockEntity owner){
                    controllers++;h.assertTrue(owner.tank.getFluidAmount()==amount,"Partial move changed owned cargo");
                }
            }
            h.assertTrue(controllers==1,"Expanded move duplicated or lost controller");
            var back=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class)
                .newInstance(destination,root,0,Rotation.NONE,h.getLevel());
            move.invoke(null,h.getLevel(),back,selected.stream().map(p->p.offset(0,8,0)).toList());
            var restored=FluidSourceVaultBlock.controller(h.getLevel(),root);
            h.assertTrue(restored!=null&&restored.tank.getFluidAmount()==amount,"Rejoining halves did not restore cargo");
            restored.tank.drain(100,FluidAction.EXECUTE);
            h.assertTrue(restored.tank.getFluidAmount()==amount-(infinite?0:100),"Rejoining changed activation");
            for(var pos:FluidSourceVaultBlock.volume(root))h.getLevel().removeBlockEntity(pos);
            for(var pos:FluidSourceVaultBlock.volume(root))h.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        }h.succeed();
    }
    @GameTest(template="empty") public static void nativeVaultActivationAndShellAccessSurviveEveryRotationAxis(GameTestHelper h) throws AssemblyException {
        var block=CopperDynamics.FLUID_SOURCE_VAULT.get();var root=h.absolutePos(new BlockPos(5,5,5));
        for(var axis:Direction.Axis.values())for(boolean infinite:new boolean[]{false,true}){
            h.getLevel().setBlock(root,block.defaultBlockState(),3);
            block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
            var original=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);
            int amount=infinite?FluidSourceVaultBlockEntity.threshold():4321;
            original.tank.fill(new FluidStack(Fluids.WATER,amount),FluidAction.EXECUTE);
            var old=original.tank;
            var moving=new BearingContraption(false,Direction.UP);
            h.assertTrue(moving.assemble(h.getLevel(),root.below())&&moving.getBlocks().size()==27,"Vault capture incomplete");
            moving.getStorage().initialize();moving.removeBlocksFromWorld(h.getLevel(),BlockPos.ZERO);
            h.assertTrue(old.drain(100,FluidAction.EXECUTE).isEmpty(),"Removed world vault still supplied fluid");
            var restored=Contraption.fromNBT(h.getLevel(),moving.writeNBT(h.getLevel().registryAccess(),false),false);
            var transform=new StructureTransform(root,axis,Rotation.CLOCKWISE_90,Mirror.NONE);
            for(var info:restored.getBlocks().values())h.getLevel().setBlock(transform.apply(info.pos()),Blocks.AIR.defaultBlockState(),3);
            restored.addBlocksToWorld(h.getLevel(),transform);
            for(var info:restored.getBlocks().values()){
                var pos=transform.apply(info.pos());var actual=FluidSourceVaultBlock.controller(h.getLevel(),pos);
                h.assertTrue(actual!=null&&actual.tank.getFluidAmount()==amount,"Vault data lost after "+axis+" rotation");
                for(var side:Direction.values()){
                    var port=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                    boolean expected=FluidSourceVaultBlock.isFluidPort(pos,h.getLevel().getBlockState(pos),side);
                    h.assertTrue(expected?port!=null&&port.drain(100,FluidAction.SIMULATE).getAmount()==100:port==null,"Rotated shell port mismatch");
                }
            }
            var actual=FluidSourceVaultBlock.controller(h.getLevel(),root);
            actual.tank.drain(100,FluidAction.EXECUTE);
            h.assertTrue(actual.tank.getFluidAmount()==amount-(infinite?0:100),"Activation changed on landing");
            for(var info:restored.getBlocks().values())h.getLevel().removeBlockEntity(transform.apply(info.pos()));
            for(var info:restored.getBlocks().values())h.getLevel().setBlock(transform.apply(info.pos()),Blocks.AIR.defaultBlockState(),3);
        }h.succeed();
    }

    @GameTest(template="empty") public static void realSableVaultSublevelPreservesFiniteAndInfiniteStorage(GameTestHelper h) throws Exception {
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        for(boolean infinite:new boolean[]{false,true}){
            var root=h.absolutePos(new BlockPos(4,3,4));var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(root,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),root,block.defaultBlockState(),null,new ItemStack(block));
            int amount=infinite?FluidSourceVaultBlockEntity.threshold():4321;
            var old=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(root);old.tank.fill(new FluidStack(Fluids.WATER,amount),FluidAction.EXECUTE);
            var boxType=Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3ic");
            var box=Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3i").getConstructor(int.class,int.class,int.class,int.class,int.class,int.class)
                .newInstance(root.getX()-1,root.getY(),root.getZ()-1,root.getX()+1,root.getY()+2,root.getZ()+1);
            var sub=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("assembleBlocks",net.minecraft.server.level.ServerLevel.class,BlockPos.class,Iterable.class,boxType)
                .invoke(null,h.getLevel(),root,FluidSourceVaultBlock.volume(root),box);
            var plot=sub.getClass().getMethod("getPlot").invoke(sub);
            var local=(BlockPos)plot.getClass().getMethod("getCenterBlock").invoke(plot);
            var actual=FluidSourceVaultBlock.controller(h.getLevel(),local);
            h.assertTrue(actual!=null&&actual.tank.getFluidAmount()==amount,"Real sublevel vault lost cargo");
            h.assertTrue(old.tank.drain(100,FluidAction.EXECUTE).isEmpty(),"Old world source still active");
            for(var pos:FluidSourceVaultBlock.volume(local)){
                var port=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
                boolean expected=FluidSourceVaultBlock.isFluidPort(pos,h.getLevel().getBlockState(pos),Direction.UP);
                h.assertTrue(expected?port!=null&&port.drain(100,FluidAction.SIMULATE).getAmount()==100:port==null,"Sublevel shell port mismatch");
            }
            var saved=actual.saveWithFullMetadata(h.getLevel().registryAccess());actual.loadWithComponents(saved,h.getLevel().registryAccess());
            actual.tank.drain(100,FluidAction.EXECUTE);
            h.assertTrue(actual.tank.getFluidAmount()==amount-(infinite?0:100),"Sublevel reload changed activation");
        }h.succeed();
    }
}

