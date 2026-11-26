package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidArmItem;
import dev.ccd.content.FluidHatchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidArmSelectionTests {
    @GameTest(template="empty") public static void hatchAnimationTargetsActualFrontSurface(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        try{
            var position=dev.ccd.logistics.FluidArmPoint.class.getDeclaredMethod("getInteractionPositionVector");
            position.setAccessible(true);
            for(var inward:Direction.Plane.HORIZONTAL){
                h.setBlock(pos,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,inward));
                var absolute=h.absolutePos(pos);var state=h.getBlockState(pos);
                var point=new dev.ccd.logistics.FluidArmPoint(h.getLevel(),absolute,state,inward.getOpposite(),
                    com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.TAKE);
                var target=(Vec3)position.invoke(point);
                var bounds=state.getShape(h.getLevel(),absolute).bounds().move(absolute);
                var outward=inward.getOpposite();
                double expected=outward.getAxis()==Direction.Axis.X
                    ?outward.getStepX()>0?bounds.maxX:bounds.minX
                    :outward.getStepZ()>0?bounds.maxZ:bounds.minZ;
                h.assertTrue(Math.abs(outward.getAxis().choose(target.x,target.y,target.z)-expected)<1e-6,"Animation misses hatch surface: "+inward);
                h.assertTrue(Math.abs(target.y-bounds.getCenter().y)<1e-6,"Animation misses hatch height");
            }
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
        h.succeed();
    }
    @GameTest(template="empty") public static void hatchRimClicksSelectInsteadOfPlacing(GameTestHelper h){
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos.north(),CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(pos,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.NORTH));
        var player=h.makeMockPlayer(GameType.CREATIVE);
        var stack=new ItemStack(CopperDynamics.FLUID_ARM_ITEM.get());player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var item=(FluidArmItem)stack.getItem();
        int clicks=0;
        for(var face:Direction.values()){
            var context=new UseOnContext(h.getLevel(),player,InteractionHand.MAIN_HAND,stack,
                new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),face,h.absolutePos(pos),false));
            h.assertTrue(item.useOn(context).consumesAction(),"Hatch face was not handled: "+face);
            var points=FluidArmItem.selected(stack,h.getLevel());
            h.assertTrue(points.size()==1&&points.getFirst().face()==Direction.SOUTH,"Rim hit selected wrong face");
            h.assertTrue(points.getFirst().input()==(++clicks%2==1),"Selection toggled more than once");
            h.assertTrue(!h.getBlockState(pos.relative(face)).is(CopperDynamics.FLUID_ARM.get()),"Click placed an arm");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void preselectedTargetsSurvivePlacement(GameTestHelper h){
        var hatch=new BlockPos(2,2,2);var armPos=new BlockPos(3,2,2);
        h.setBlock(hatch.north(),CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(hatch,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.NORTH));
        h.setBlock(armPos.below(),net.minecraft.world.level.block.Blocks.ANDESITE);
        var player=h.makeMockPlayer(GameType.CREATIVE);
        var stack=new ItemStack(CopperDynamics.FLUID_ARM_ITEM.get());player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var item=(FluidArmItem)stack.getItem();
        item.onItemUseFirst(stack,new UseOnContext(h.getLevel(),player,InteractionHand.MAIN_HAND,stack,
            new BlockHitResult(Vec3.atCenterOf(h.absolutePos(hatch)),Direction.SOUTH,h.absolutePos(hatch),false)));
        h.assertTrue(FluidArmItem.selected(stack,h.getLevel()).size()==1,"Preselection failed");
        item.useOn(new UseOnContext(h.getLevel(),player,InteractionHand.MAIN_HAND,stack,
            new BlockHitResult(Vec3.atCenterOf(h.absolutePos(armPos.below())).add(0,.5,0),Direction.UP,h.absolutePos(armPos.below()),false)));
        var arm=h.getBlockEntity(armPos);
        h.assertTrue(arm instanceof dev.ccd.content.FluidArmBlockEntity,"Arm not placed");
        var saved=arm.saveWithFullMetadata(h.getLevel().registryAccess());
        h.assertTrue(saved.getList("InteractionPoints",10).size()==1,"Placement lost preselected targets: "+saved);
        ((dev.ccd.content.FluidArmBlockEntity)arm).tick();
        var access=(dev.ccd.mixin.FluidArmAccessor)(Object)arm;
        h.assertTrue(access.ccd$inputs().size()==1,"Initialization discarded preselected input: "+saved);
        h.assertTrue(arm.saveWithFullMetadata(h.getLevel().registryAccess()).getList("InteractionPoints",10).size()==1,"Target lost after initialization");
        h.succeed();
    }
    @GameTest(template="empty") public static void destructionReturnsHeldFluid(GameTestHelper h) {
        var pos=new BlockPos(2,1,2);
        h.setBlock(pos,CopperDynamics.FLUID_ARM.get());
        var arm=(dev.ccd.content.FluidArmBlockEntity)h.getBlockEntity(pos);
        ((dev.ccd.mixin.FluidArmAccessor)(Object)arm).ccd$held(dev.ccd.content.FluidArmCargoItem.containing(
            new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000)));
        h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);
        var drops=h.getLevel().getEntitiesOfClass(com.simibubi.create.content.logistics.box.PackageEntity.class,
            new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(2));
        h.assertTrue(drops.stream().mapToInt(e->dev.ccd.content.FluidPackageItem.contents(e.box).getAmount()).sum()==1000,"Held fluid lost on destruction");
        h.assertTrue(drops.stream().noneMatch(e->e.box.getItem() instanceof dev.ccd.content.FluidArmCargoItem),"Internal cargo escaped");
        h.succeed();
    }
    @GameTest(template="empty") public static void rightClickCyclesLeftClickRemoves(GameTestHelper h) {
        var pos=new BlockPos(2,1,2);
        h.setBlock(pos.north(),CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(pos,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(FluidHatchBlock.FACING,Direction.NORTH));
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        var stack=new ItemStack(CopperDynamics.FLUID_ARM_ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var item=(FluidArmItem)stack.getItem();
        h.assertTrue(h.getBlockEntity(pos) instanceof dev.ccd.content.FluidHatchBlockEntity,"Hatch entity missing");
        var face=h.getBlockState(pos).getValue(FluidHatchBlock.FACING).getOpposite();
        var hit=new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),face,h.absolutePos(pos),false);
        var context=new UseOnContext(h.getLevel(),player,InteractionHand.MAIN_HAND,stack,hit);
        h.assertTrue(dev.ccd.logistics.FluidArmPoint.interactionHandler(h.getLevel(),h.absolutePos(pos),face)!=null,"Test face unavailable");
        for(int i=0;i<4;i++) {
            item.onItemUseFirst(stack,context);
            var selected=FluidArmItem.selected(stack,h.getLevel());
            h.assertTrue(selected.size()==1 && selected.getFirst().input()==(i%2==0),"Right click cycle incorrect: iteration="+i+" selection="+selected);
        }
        h.assertTrue(!item.canAttackBlock(h.getBlockState(pos),h.getLevel(),h.absolutePos(pos),player),"Selected target can be broken");
        h.assertTrue(FluidArmItem.deselect(stack,h.getLevel(),h.absolutePos(pos),player),"Left-click removal failed");
        h.assertTrue(FluidArmItem.selected(stack,h.getLevel()).isEmpty(),"Target remained selected");
        h.succeed();
    }
}
