package dev.ccd.gametest;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import dev.ccd.content.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class RemoteFlightCompatTests {
    @GameTest(template="empty",timeoutTicks=300)
    public static void cardboardPlaneFlightPreservesFluidPackage(GameTestHelper h){
        if(!Boolean.getBoolean("ccd.remoteDeliveryProbe")){h.succeed();return;}
        try{
            var destination=h.absolutePos(new BlockPos(3,3,3));
            var box=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,3500));
            com.simibubi.create.content.logistics.box.PackageItem.addAddress(box,"CCD-Plane");
            var targetType=Class.forName("com.kreidev.cmpackagecouriers.CourierTarget");
            var target=targetType.getConstructor(String.class,net.minecraft.world.level.Level.class,BlockPos.class)
                .newInstance("CCD-Plane",h.getLevel(),destination);
            var type=Class.forName("com.kreidev.cmpackagecouriers.plane.CardboardPlane");
            var plane=type.getConstructor(net.minecraft.world.level.Level.class,targetType,ItemStack.class).newInstance(h.getLevel(),target,box.copy());
            type.getMethod("setPos",Vec3.class).invoke(plane,Vec3.atCenterOf(destination).add(0,0,-8));
            final int[] ticks={0};
            h.onEachTick(()->{
                try{
                    type.getMethod("tick",net.minecraft.server.MinecraftServer.class).invoke(plane,h.getLevel().getServer());ticks[0]++;
                    if(type.getField("forRemoval").getBoolean(plane)){
                        var drops=h.getLevel().getEntitiesOfClass(com.simibubi.create.content.logistics.box.PackageEntity.class,new AABB(destination).inflate(4));
                        h.assertTrue(drops.stream().anyMatch(drop->ItemStack.matches(drop.box,box)),"Plane arrival lost sealed package");
                        org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS plane actual flight ticks={}",ticks[0]);
                        drops.forEach(net.minecraft.world.entity.Entity::discard);h.succeed();
                    }
                }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
            });
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty",timeoutTicks=1200)
    public static void mobileBeeFliesToStationWithMixedCargo(GameTestHelper h){
        if(!Boolean.getBoolean("ccd.remoteDeliveryProbe")){h.succeed();return;}
        try{
            var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create_mobile_packages:bee_port")));
            var station=h.getBlockEntity(pos);
            var items=new net.neoforged.neoforge.items.ItemStackHandler(9);items.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var box=CompositePackageItem.containing(items,java.util.List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000)));
            com.simibubi.create.content.logistics.box.PackageItem.addAddress(box,"CCD-Flight");
            var type=Class.forName("de.theidler.create_mobile_packages.robo.VirtualRobo");
            var robo=type.getConstructor(net.minecraft.server.level.ServerLevel.class,java.util.UUID.class,ItemStack.class,BlockPos.class,java.util.UUID.class)
                .newInstance(h.getLevel(),java.util.UUID.randomUUID(),box.copy(),absolute.offset(0,0,-8),java.util.UUID.randomUUID());
            var targetType=Class.forName("de.theidler.create_mobile_packages.robo.BeePortBlockEntityTarget");
            var target=targetType.getConstructors()[0].newInstance(station);
            var targetField=type.getDeclaredField("target");targetField.setAccessible(true);targetField.set(robo,target);
            var controllerField=type.getDeclaredField("behaviorController");controllerField.setAccessible(true);
            var controller=controllerField.get(robo);
            var stateType=Class.forName("de.theidler.create_mobile_packages.entities.robo_entity.RoboBeeState");
            controller.getClass().getMethod("setState",stateType).invoke(controller,stateType.getField("TAKEOFF").get(null));
            var start=(Vec3)type.getMethod("getCurrentPos").invoke(robo);
            var tick=type.getMethod("tick",net.minecraft.server.level.ServerLevel.class);
            final int[] ticks={0};final boolean[] moved={false};
            h.onEachTick(()->{
                try{
                    tick.invoke(robo,h.getLevel());ticks[0]++;
                    moved[0]|=((Vec3)type.getMethod("getCurrentPos").invoke(robo)).distanceToSqr(start)>1;
                    var cargo=(ItemStack)type.getMethod("getItemStack").invoke(robo);
                    if(!cargo.isEmpty())h.assertTrue(ItemStack.matches(cargo,box),"Bee changed in-flight cargo");
                    else{
                        h.assertTrue(moved[0],"Bee did not travel");
                        var data=station.saveWithFullMetadata(h.getLevel().registryAccess());
                        h.assertTrue(data.toString().contains("ccd:composite_fluids"),"Station omitted delivered fluid data: "+data);
                        type.getMethod("despawnEntity").invoke(robo);
                        org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS mobile actual flight ticks={} payload={}",ticks[0],data);
                        h.succeed();
                    }
                }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
            });
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty",timeoutTicks=1200)
    public static void biotechTaskManagerDeliversMixedCargo(GameTestHelper h){
        if(!Boolean.getBoolean("ccd.remoteDeliveryProbe")){h.succeed();return;}
        try{
            var pos=new BlockPos(3,3,3);var absolute=h.absolutePos(pos);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create_biotech:allay_port")));
            var station=h.getBlockEntity(pos);
            var items=new net.neoforged.neoforge.items.ItemStackHandler(9);items.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var box=CompositePackageItem.containing(items,java.util.List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000)));
            var taskType=Class.forName("com.nobodiiiii.createbiotech.content.allay.logistics.courier.AllayCourierTask");
            var returnType=Class.forName("com.nobodiiiii.createbiotech.content.allay.logistics.courier.AllayCourierReturnMode");
            var factory=java.util.Arrays.stream(taskType.getMethods()).filter(m->m.getName().equals("forPackageToAllayPort")).findFirst().orElseThrow();
            var task=factory.invoke(null,java.util.UUID.randomUUID(),box.copy(),h.getLevel(),h.getLevel().dimension(),absolute,null,
                Vec3.atCenterOf(absolute.offset(0,4,-8)),new Vec3(0,0,1),null,null,null,null,returnType.getField("ALWAYS_DOCK").get(null));
            var manager=Class.forName("com.nobodiiiii.createbiotech.content.allay.logistics.courier.AllayCourierTaskManager");
            h.assertTrue((Boolean)manager.getMethod("addTask",net.minecraft.server.MinecraftServer.class,taskType).invoke(null,h.getLevel().getServer(),task),"Task rejected");
            h.succeedWhen(()->{
                var data=station.saveWithFullMetadata(h.getLevel().registryAccess());
                h.assertTrue(data.toString().contains("ccd:composite_fluids"),"Awaiting allay delivery");
                org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS biotech managed flight payload={}",data);
            });
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
}
