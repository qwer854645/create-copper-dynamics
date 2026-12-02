package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class SableCompatTests {
    @GameTest(template="empty",timeoutTicks=200) public static void realSableSublevelRetainsTankAndRejectsWorldArmTargets(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,3,3));
            h.getLevel().setBlock(origin,CopperDynamics.SMART_FLUID_TANK.get().defaultBlockState(),3);
            var tank=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(origin);
            tank.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,4000),FluidAction.EXECUTE);
            var boxType=Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3ic");
            var box=Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3i").getConstructor(int.class,int.class,int.class,int.class,int.class,int.class).newInstance(origin.getX(),origin.getY(),origin.getZ(),origin.getX(),origin.getY(),origin.getZ());
            var sub=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("assembleBlocks",net.minecraft.server.level.ServerLevel.class,BlockPos.class,Iterable.class,boxType).invoke(null,h.getLevel(),origin,java.util.List.of(origin),box);
            var plot=sub.getClass().getMethod("getPlot").invoke(sub);
            var local=(BlockPos)plot.getClass().getMethod("getCenterBlock").invoke(plot);
            h.assertTrue(!dev.ccd.compat.SableTargets.sameSpace(h.getLevel(),local,origin),"Real sublevel accepted main-world target");
            h.assertTrue(dev.ccd.compat.SableTargets.sameSpace(h.getLevel(),local,local.east()),"Same sublevel target rejected");
            var actual=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(local);
            h.assertTrue(actual!=null&&actual.inventory.amount()==4000,"Real sublevel assembly lost tank fluid");
            var atomizerPos=local.east();
            h.getLevel().setBlock(atomizerPos,CopperDynamics.FLUID_ATOMIZER.get().defaultBlockState(),3);
            var atomizer=(FluidAtomizerBlockEntity)h.getLevel().getBlockEntity(atomizerPos);
            var current=atomizer.getAirCurrent();
            var update=java.util.Arrays.stream(current.getClass().getMethods()).filter(m->m.getName().contains("sable$updateSubLevel")).findFirst().orElseThrow();
            update.invoke(current,new org.spongepowered.asm.mixin.injection.callback.CallbackInfo("tick",false));
            var pose=sub.getClass().getMethod("logicalPose").invoke(sub);
            var worldCenter=(net.minecraft.world.phys.Vec3)pose.getClass().getMethod("transformPosition",net.minecraft.world.phys.Vec3.class).invoke(pose,net.minecraft.world.phys.Vec3.atCenterOf(atomizerPos));
            var pig=net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());pig.setPos(worldCenter);
            var projected=dev.ccd.compat.SableAirflow.bounds(current,pig);
            h.assertTrue(Math.abs(projected.getCenter().x-(atomizerPos.getX()+.5))<.01&&Math.abs(projected.getCenter().z-(atomizerPos.getZ()+.5))<.01,"Actual sublevel airflow projection stayed in world coordinates");
            var projectedPosition=dev.ccd.compat.SableAirflow.position(current,pig);
            h.assertTrue(projectedPosition.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(atomizerPos))<.0001,
                "Airflow position and bounding box use different coordinate spaces");
            // Rotate the real sub-level pose, rather than only rotating block states.
            var orientation=pose.getClass().getMethod("orientation").invoke(pose);
            orientation.getClass().getMethod("rotateY",double.class).invoke(orientation,Math.PI/2);
            worldCenter=(net.minecraft.world.phys.Vec3)pose.getClass().getMethod("transformPosition",net.minecraft.world.phys.Vec3.class).invoke(pose,net.minecraft.world.phys.Vec3.atCenterOf(atomizerPos));
            pig.setPos(worldCenter);projected=dev.ccd.compat.SableAirflow.bounds(current,pig);
            h.assertTrue(Math.abs(projected.getCenter().x-(atomizerPos.getX()+.5))<.01&&Math.abs(projected.getCenter().z-(atomizerPos.getZ()+.5))<.01,"Rotated real sublevel airflow projection is incorrect");
            var potion=com.simibubi.create.content.fluids.potion.PotionFluid.of(1000,new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.LONG_SWIFTNESS),com.simibubi.create.content.fluids.potion.PotionFluid.BottleType.REGULAR);
            var selection=new dev.ccd.atomizing.AtomizingRules.Selection("ccd:potions",null,null,1,20,true);
            for(var entry:java.util.Map.of("active",(Object)selection,"activeFluid",potion,"mistActive",true).entrySet()){
                var field=FluidAtomizerBlockEntity.class.getDeclaredField(entry.getKey());field.setAccessible(true);field.set(atomizer,entry.getValue());
            }
            current.bounds=new net.minecraft.world.phys.AABB(atomizerPos).inflate(.25);
            var pulse=FluidAtomizerBlockEntity.class.getDeclaredMethod("pulseEntities",java.util.List.class);pulse.setAccessible(true);pulse.invoke(atomizer,java.util.List.of(pig));
            h.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED),"Rotated real sublevel mist did not apply potion effect");
            var outside=net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());outside.setPos(worldCenter.add(20,0,0));
            var nextPulse=FluidAtomizerBlockEntity.class.getDeclaredField("nextEntityPulse");nextPulse.setAccessible(true);nextPulse.setLong(atomizer,0);
            pulse.invoke(atomizer,java.util.List.of(outside));
            h.assertTrue(!outside.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED),"Mist affected entity outside transformed bounds");
            // Native Sable policy must also hold at CCD's actual configuration entry.
            var armPos=local.east(2);h.getLevel().setBlock(armPos,CopperDynamics.FLUID_ARM.get().defaultBlockState(),3);
            h.getLevel().setBlock(origin,CopperDynamics.COPPER_WATER_BASIN.get().defaultBlockState(),3);
            var arm=(FluidArmBlockEntity)h.getLevel().getBlockEntity(armPos);
            var worldPoint=new dev.ccd.logistics.FluidArmPoint(h.getLevel(),origin,h.getLevel().getBlockState(origin),Direction.UP,com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.Mode.TAKE);
            arm.configure(java.util.List.of(worldPoint));
            h.assertTrue(((dev.ccd.mixin.FluidArmAccessor)(Object)arm).ccd$pointTag().isEmpty(),"CCD configuration retained cross-space target");
            h.runAfterDelay(10,()->{
                h.assertTrue(actual.inventory.drain(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,500),FluidAction.EXECUTE).getAmount()==500,"Real sublevel capability drain failed");
                h.assertTrue(actual.inventory.amount()==3500,"Real sublevel contents changed unexpectedly");
                var supplyPos=local.west();h.getLevel().setBlock(supplyPos,CopperDynamics.COPPER_WATER_SUPPLY.get().defaultBlockState(),3);
                h.runAfterDelay(25,()->{
                    h.assertTrue(actual.inventory.amount()>3500,"Actual Sable sublevel did not tick automatic water supply");h.succeed();
                });
            });
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void sableArmWorldTargetsRetainNativePolicy(GameTestHelper h){
        var arm=h.absolutePos(new BlockPos(2,2,2));var target=arm.east();
        h.assertTrue(dev.ccd.compat.SableTargets.sameSpace(h.getLevel(),arm,target),"Ordinary world targets rejected");
        h.assertTrue(dev.ccd.compat.SableTargets.sameSpace(h.getLevel(),arm,arm),"Same position rejected");h.succeed();
    }
    @GameTest(template="empty") public static void sableActivatedVaultSurvivesFourRotatedMoves(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,2,3));var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(origin,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),origin,block.defaultBlockState(),null,new ItemStack(block));
            int goal=FluidSourceVaultBlockEntity.threshold();
            ((FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(origin)).tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,goal),FluidAction.EXECUTE);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var move=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class);
            for(int turn=0;turn<4;turn++){
                var destination=origin.above(8);
                var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
                move.invoke(null,h.getLevel(),transform,FluidSourceVaultBlock.volume(origin));origin=destination;
                var actual=FluidSourceVaultBlock.controller(h.getLevel(),origin);
                h.assertTrue(actual!=null,"Repeated move lost source controller");
                var saved=actual.saveWithFullMetadata(h.getLevel().registryAccess());actual.loadWithComponents(saved,h.getLevel().registryAccess());
                for(int repeat=0;repeat<2;repeat++)h.assertTrue(actual.tank.drain(goal,FluidAction.EXECUTE).getAmount()==goal&&actual.tank.getFluidAmount()==goal,"Move/reload lost infinite activation");
                h.assertTrue(actual.tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1000),FluidAction.EXECUTE)==0,"Activated source accepted replacement fluid");
            }h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void sableBridgeFourRotationsRestoreOriginalFilterDirections(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,3,3));
            h.getLevel().setBlock(origin,CopperDynamics.FLUID_BRIDGE.get().defaultBlockState().setValue(FluidAccessBlock.FACING,Direction.EAST),3);
            var bridge=(FluidAccessBlockEntity)h.getLevel().getBlockEntity(origin);
            bridge.filters.setFilter(Direction.WEST,new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));bridge.filters.setFilter(Direction.EAST,new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET));
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var move=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class);
            Direction water=Direction.WEST,lava=Direction.EAST;
            for(int turn=0;turn<4;turn++){
                var destination=origin.above(8);var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
                move.invoke(null,h.getLevel(),transform,java.util.List.of(origin));origin=destination;
                water=Rotation.CLOCKWISE_90.rotate(water);lava=Rotation.CLOCKWISE_90.rotate(lava);
                var actual=(FluidAccessBlockEntity)h.getLevel().getBlockEntity(origin);
                h.assertTrue(actual.filters.getFilter(water).is(net.minecraft.world.item.Items.WATER_BUCKET)&&actual.filters.getFilter(lava).is(net.minecraft.world.item.Items.LAVA_BUCKET),"Repeated rotation changed filter direction");
                h.assertTrue(actual.accepts(water,new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1))&&!actual.accepts(water,new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1)),"Repeated rotation changed filter matching");
            }h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty",timeoutTicks=160) public static void sablePartialTankMoveConservesBothSides(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        for(int n=0;n<2;n++){
            var base=h.absolutePos(new BlockPos(3+n*4,3,3));
            h.getLevel().setBlock(base,CopperDynamics.SMART_FLUID_TANK.get().defaultBlockState(),3);
            h.getLevel().setBlock(base.above(),CopperDynamics.SMART_FLUID_TANK.get().defaultBlockState(),3);
        }
        h.runAfterDelay(10,()->{try{
            for(int n=0;n<2;n++){
                var base=h.absolutePos(new BlockPos(3+n*4,3,3));
                var tank=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(base);
                tank.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,10000),FluidAction.EXECUTE);
                tank.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,2000),FluidAction.EXECUTE);
                var source=n==0?base:base.above();var destination=source.above(20);
                var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
                var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(source,destination,0,Rotation.NONE,h.getLevel());
                Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(source));
                final int index=n;
                h.runAfterDelay(10,()->{
                    long water=0,lava=0;var roots=new java.util.HashSet<BlockPos>();
                    for(var pos:java.util.List.of(destination,index==0?base.above():base)){
                        var member=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(pos);
                        h.assertTrue(member!=null,"Partial move lost member");if(!roots.add(member.getController()))continue;
                        for(int i=0;i<member.inventory.getTanks();i++){var fluid=member.inventory.getFluidInTank(i);if(fluid.getFluid()==net.minecraft.world.level.material.Fluids.WATER)water+=fluid.getAmount();if(fluid.getFluid()==net.minecraft.world.level.material.Fluids.LAVA)lava+=fluid.getAmount();}
                    }
                    h.assertTrue(water==10000&&lava==2000,"Partial Sable move changed total: movedController="+(index==0)+" "+water+"/"+lava);
                    if(index==1)h.succeed();
                });
            }
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}});
    }
    @GameTest(template="empty",timeoutTicks=160) public static void sableMovedDevicesRefreshRedstoneAtDestination(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,3,3));var destination=origin.above(20);
            var blocks=java.util.List.of(CopperDynamics.REDSTONE_FLUID_VALVE.get(),CopperDynamics.THREE_WAY_VALVE.get(),CopperDynamics.FLUID_ACCESS_PORT.get(),CopperDynamics.COPPER_WATER_SUPPLY.get(),CopperDynamics.REDSTONE_FLUID_PUMP.get());
            var positions=new java.util.ArrayList<BlockPos>();
            for(int i=0;i<blocks.size();i++){
                var pos=origin.offset(i*3,0,0);positions.add(pos);
                h.getLevel().setBlock(pos,blocks.get(i).defaultBlockState(),3);
                h.getLevel().setBlock(destination.offset(i*3,0,0).above(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
            }
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,0,Rotation.NONE,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,positions);
            h.runAfterDelay(10,()->{
                for(int i=0;i<blocks.size();i++){
                    var pos=destination.offset(i*3,0,0);var state=h.getLevel().getBlockState(pos);
                    h.assertTrue(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED),"Moved device ignored destination signal: "+blocks.get(i));
                    h.getLevel().setBlock(pos.above(),Blocks.AIR.defaultBlockState(),3);
                }
                h.runAfterDelay(10,()->{
                    for(int i=0;i<blocks.size();i++)h.assertTrue(!h.getLevel().getBlockState(destination.offset(i*3,0,0)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED),"Moved device retained removed signal: "+blocks.get(i));
                    h.succeed();
                });
            });
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void sableBridgeRotationPreservesSidedFluidFilters(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,3,3));var destination=origin.above(20);
            h.getLevel().setBlock(origin,CopperDynamics.FLUID_BRIDGE.get().defaultBlockState().setValue(FluidAccessBlock.FACING,Direction.EAST),3);
            var bridge=(FluidAccessBlockEntity)h.getLevel().getBlockEntity(origin);
            bridge.filters.setFilter(Direction.WEST,new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
            bridge.filters.setFilter(Direction.EAST,new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET));
            h.assertTrue(bridge.accepts(Direction.WEST,new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1)),"Fixture water filter unsupported before movement");
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(origin));
            var actual=(FluidAccessBlockEntity)h.getLevel().getBlockEntity(destination);
            h.assertTrue(actual.accepts(Direction.NORTH,new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1))&&!actual.accepts(Direction.NORTH,new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1)),"Rotated negative filter lost");
            h.assertTrue(actual.accepts(Direction.SOUTH,new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1))&&!actual.accepts(Direction.SOUTH,new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1)),"Rotated positive filter lost");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty",timeoutTicks=160) public static void sableMovedSupplyBoxResumesAdjacentWaterSupply(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        var origin=h.absolutePos(new BlockPos(3,3,3));
        h.getLevel().setBlock(origin,CopperDynamics.COPPER_WATER_SUPPLY.get().defaultBlockState(),3);
        h.getLevel().setBlock(origin.east(),CopperDynamics.SMART_FLUID_TANK.get().defaultBlockState(),3);
        h.runAfterDelay(25,()->{try{
            var destination=origin.above(20);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(origin,origin.east()));
            var target=(BlockPos)type.getMethod("apply",BlockPos.class).invoke(transform,origin.east());
            var tank=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(target);
            tank.inventory.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);
            h.runAfterDelay(25,()->{
                h.assertTrue(tank.inventory.amount()>0,"Moved supply box did not rebuild endpoint caches");
                h.assertTrue(tank.inventory.getFluidInTank(0).getFluid()==net.minecraft.world.level.material.Fluids.WATER,"Moved supply changed source");h.succeed();
            });
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}});
    }
    @GameTest(template="empty") public static void sableVaultMoveInvalidatesPreexistingShellCache(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,2,3));var destination=origin.above(20);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(origin,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),origin,block.defaultBlockState(),null,new ItemStack(block));
            var cache=net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.getLevel(),destination.offset(-1,0,0),Direction.WEST);
            h.assertTrue(cache.getCapability()==null,"Target not empty");
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,0,Rotation.NONE,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,FluidSourceVaultBlock.volume(origin));
            h.assertTrue(cache.getCapability()!=null,"Sable vault left shell cache unavailable");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void sableRotationPreservesFluidArmTargetFaces(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,3,3));var destination=origin.offset(0,20,0);
            h.getLevel().setBlock(origin,CopperDynamics.FLUID_ARM.get().defaultBlockState(),3);
            var arm=(dev.ccd.mixin.FluidArmAccessor)h.getLevel().getBlockEntity(origin);
            var points=new net.minecraft.nbt.ListTag();var point=new net.minecraft.nbt.CompoundTag();
            point.putString("Type","ccd:fluid_arm_point");point.put("Pos",net.minecraft.nbt.NbtUtils.writeBlockPos(new BlockPos(2,0,0)));point.putInt("FluidFace",Direction.WEST.get3DDataValue());point.putString("Mode","TAKE");points.add(point);arm.ccd$pointTag(points);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(origin));
            var actual=(dev.ccd.mixin.FluidArmAccessor)h.getLevel().getBlockEntity(destination);
            var saved=actual.ccd$pointTag().getCompound(0);
            h.assertTrue(net.createmod.catnip.nbt.NBTHelper.readBlockPos(saved,"Pos").equals(new BlockPos(0,0,2))&&saved.getInt("FluidFace")==Direction.NORTH.get3DDataValue(),"Sable rotation lost CCD arm target or fluid face: "+saved);h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty",timeoutTicks=160) public static void sableRotatesHorizontalMultifluidTank(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        var local=new BlockPos(3,3,3);h.setBlock(local,CopperDynamics.HORIZONTAL_SMART_TANK.get());h.setBlock(local.east(),CopperDynamics.HORIZONTAL_SMART_TANK.get());
        h.runAfterDelay(10,()->{try{
            var origin=h.absolutePos(local);var destination=origin.offset(0,20,0);
            var be=(SmartFluidTankBlockEntity)h.getBlockEntity(local);be.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,10000),FluidAction.EXECUTE);be.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,2000),FluidAction.EXECUTE);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(origin,origin.east()));
            h.runAfterDelay(10,()->{
                var actual=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(destination);long water=0,lava=0;
                for(int i=0;i<actual.inventory.getTanks();i++){var f=actual.inventory.getFluidInTank(i);if(f.getFluid()==net.minecraft.world.level.material.Fluids.WATER)water+=f.getAmount();if(f.getFluid()==net.minecraft.world.level.material.Fluids.LAVA)lava+=f.getAmount();}
                h.assertTrue(water==10000&&lava==2000,"Sable horizontal rotation lost fluid: "+water+"/"+lava);h.succeed();
            });
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}});
    }
    @GameTest(template="empty",timeoutTicks=160) public static void sableMovesMultifluidTankWithoutTruncation(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        var local=new BlockPos(3,3,3);h.setBlock(local,CopperDynamics.SMART_FLUID_TANK.get());h.setBlock(local.above(),CopperDynamics.SMART_FLUID_TANK.get());
        h.runAfterDelay(10,()->{try{
            var origin=h.absolutePos(local);var destination=origin.offset(0,20,0);
            var be=(SmartFluidTankBlockEntity)h.getBlockEntity(local);be.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,10000),FluidAction.EXECUTE);be.inventory.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA,2000),FluidAction.EXECUTE);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class).newInstance(origin,destination,0,Rotation.NONE,h.getLevel());
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class).invoke(null,h.getLevel(),transform,java.util.List.of(origin,origin.above()));
            h.runAfterDelay(10,()->{
                var actual=(SmartFluidTankBlockEntity)h.getLevel().getBlockEntity(destination);long water=0,lava=0;
                for(int i=0;i<actual.inventory.getTanks();i++){var f=actual.inventory.getFluidInTank(i);if(f.getFluid()==net.minecraft.world.level.material.Fluids.WATER)water+=f.getAmount();if(f.getFluid()==net.minecraft.world.level.material.Fluids.LAVA)lava+=f.getAmount();}
                h.assertTrue(water==10000&&lava==2000,"Sable tank move truncated fluid: "+water+"/"+lava);h.succeed();
            });
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}});
    }
    @GameTest(template="empty") public static void vaultVanillaRotationMatchesStructureTransform(GameTestHelper h){
        var block=CopperDynamics.FLUID_SOURCE_VAULT.get();var origin=new BlockPos(3,2,3);
        for(var rotation:Rotation.values()){
            var transform=new com.simibubi.create.content.contraptions.StructureTransform(BlockPos.ZERO,Direction.Axis.Y,rotation,Mirror.NONE);
            for(var part:FluidSourceVaultBlock.volume(origin)){
                var state=block.defaultBlockState().setValue(FluidSourceVaultBlock.X,part.getX()-origin.getX()+1).setValue(FluidSourceVaultBlock.Y,part.getY()-origin.getY()).setValue(FluidSourceVaultBlock.Z,part.getZ()-origin.getZ()+1);
                h.assertTrue(state.rotate(rotation)==transform.apply(state),"Sable rotation differs from Create rotation");
                h.assertTrue(FluidSourceVaultBlock.root(transform.apply(part),state.rotate(rotation)).equals(transform.apply(origin)),"Rotated shell lost root");
            }
        }h.succeed();
    }
    @GameTest(template="empty") public static void releasedSableMovesCompleteVaultWithFluid(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable")){h.succeed();return;}
        try{
            var origin=h.absolutePos(new BlockPos(3,2,3));var destination=origin.offset(8,0,0);var block=CopperDynamics.FLUID_SOURCE_VAULT.get();
            h.getLevel().setBlock(origin,block.defaultBlockState(),3);block.setPlacedBy(h.getLevel(),origin,block.defaultBlockState(),null,new ItemStack(block));
            var be=(FluidSourceVaultBlockEntity)h.getLevel().getBlockEntity(origin);be.tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,4321),FluidAction.EXECUTE);
            var type=Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper$AssemblyTransform");
            var transform=type.getConstructor(BlockPos.class,BlockPos.class,int.class,Rotation.class,net.minecraft.server.level.ServerLevel.class)
                .newInstance(origin,destination,-1,Rotation.CLOCKWISE_90,h.getLevel());
            var apply=type.getMethod("apply",BlockPos.class);
            for(var pos:FluidSourceVaultBlock.volume(origin))h.getLevel().setBlock((BlockPos)apply.invoke(transform,pos),Blocks.AIR.defaultBlockState(),3);
            Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper").getMethod("moveBlocks",net.minecraft.server.level.ServerLevel.class,type,Iterable.class)
                .invoke(null,h.getLevel(),transform,FluidSourceVaultBlock.volume(origin));
            for(var pos:FluidSourceVaultBlock.volume(origin)){
                var target=(BlockPos)apply.invoke(transform,pos);var controller=FluidSourceVaultBlock.controller(h.getLevel(),target);
                h.assertTrue(controller!=null&&controller.getBlockPos().equals(destination)&&controller.tank.getFluidAmount()==4321,"Released Sable move lost vault root or contents: "+target+" state="+h.getLevel().getBlockState(target)+" root="+controller);
                h.assertTrue(h.getLevel().getBlockState(pos).isAir(),"Original shell remains");
            }
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(origin).inflate(4)).isEmpty(),"Sable assembly duplicated vault item");
            org.slf4j.LoggerFactory.getLogger("CCD-Sable-Test").info("PASS released Sable moveBlocks rotated all 27 vault parts and retained 4321 mB");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void airflowProjectionHookResolvesForAtomizer(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);var current=atomizer.getAirCurrent();
        var entity=net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());entity.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos)));
        if(net.neoforged.fml.ModList.get().isLoaded("sable")){
            try{
                // Sable initializes its weak containing-sublevel reference at AirCurrent tick HEAD.
                var update=java.util.Arrays.stream(current.getClass().getMethods()).filter(m->m.getName().contains("sable$updateSubLevel")).findFirst().orElseThrow(()->new IllegalStateException(java.util.Arrays.toString(current.getClass().getMethods())));
                update.invoke(current,new org.spongepowered.asm.mixin.injection.callback.CallbackInfo("tick",false));
                h.assertTrue(java.util.Arrays.stream(current.getClass().getMethods()).anyMatch(m->m.getName().contains("sable$reverseProjectEntityBB")&&m.getReturnType()==net.minecraft.world.phys.AABB.class),"Released airflow projection missing");
            }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
        }
        h.assertTrue(dev.ccd.compat.SableAirflow.bounds(current,entity).equals(entity.getBoundingBox()),"World-space fallback changed entity bounds");h.succeed();
    }
}
