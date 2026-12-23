package dev.ccd.gametest;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import dev.ccd.content.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class RemoteDeliveryCompatTests {
    @GameTest(template="empty") public static void releasedStationDeliveryAndFullInventoryKeepCargo(GameTestHelper h){
        if(!Boolean.getBoolean("ccd.remoteDeliveryProbe")){h.succeed();return;}
        try{
            var slots=new net.neoforged.neoforge.items.ItemStackHandler(9);slots.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var box=CompositePackageItem.containing(slots,java.util.List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000)));
            com.simibubi.create.content.logistics.box.PackageItem.addAddress(box,"CCD-Station");
            for(String mod:java.util.List.of("create_mobile_packages","create_biotech")){
                if(!net.neoforged.fml.ModList.get().isLoaded(mod))throw new IllegalStateException("Probe requires "+mod);
                String id=mod.equals("create_mobile_packages")?"bee_port":"allay_port";
                var key=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(mod,id);
                h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(key),"Station missing: "+key);
                var pos=new net.minecraft.core.BlockPos(mod.equals("create_mobile_packages")?1:4,2,2);
                h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key));
                var station=h.getBlockEntity(pos);
                boolean mobile=mod.equals("create_mobile_packages");
                var receive=mobile?station.getClass().getMethod("addItemStack",ItemStack.class,boolean.class)
                    :station.getClass().getMethod("receivePackage",ItemStack.class);
                boolean accepted=(Boolean)(mobile?receive.invoke(station,box.copy(),false):receive.invoke(station,box.copy()));
                h.assertTrue(accepted,"Station rejected fluid parcel: "+mod);
                var saved=station.saveWithFullMetadata(h.getLevel().registryAccess());
                station.loadWithComponents(saved,h.getLevel().registryAccess());
                h.assertTrue(saved.equals(station.saveWithFullMetadata(h.getLevel().registryAccess())),"Station reload changed cargo: "+mod);
                int count=1;
                while(count<128){
                    boolean next=(Boolean)(mobile?receive.invoke(station,box.copy(),false):receive.invoke(station,box.copy()));
                    if(!next)break;count++;
                }
                h.assertTrue(count<128,"Station did not reject full inventory: "+mod);
                var full=station.saveWithFullMetadata(h.getLevel().registryAccess());
                boolean rejected=!(Boolean)(mobile?receive.invoke(station,box.copy(),false):receive.invoke(station,box.copy()));
                h.assertTrue(rejected&&full.equals(station.saveWithFullMetadata(h.getLevel().registryAccess())),"Full station changed contents: "+mod);
                org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS station save/reload/full {} capacity={}",mod,count);
            }
            var roboType=Class.forName("de.theidler.create_mobile_packages.robo.VirtualRobo");
            var robo=roboType.getConstructor(net.minecraft.server.level.ServerLevel.class,java.util.UUID.class,ItemStack.class,net.minecraft.core.BlockPos.class,java.util.UUID.class)
                .newInstance(h.getLevel(),java.util.UUID.randomUUID(),box.copy(),h.absolutePos(new net.minecraft.core.BlockPos(1,2,2)),java.util.UUID.randomUUID());
            var tag=(net.minecraft.nbt.CompoundTag)roboType.getMethod("serializeNBT").invoke(robo);
            var restored=roboType.getMethod("deserializeNBT",net.minecraft.server.level.ServerLevel.class,net.minecraft.nbt.CompoundTag.class).invoke(null,h.getLevel(),tag);
            h.assertTrue(ItemStack.matches(box,(ItemStack)roboType.getMethod("getItemStack").invoke(restored)),"Robo in-flight reload lost fluid payload");
            org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS robo in-flight save/reload");
            h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void releasedCourierDeliveryPreservesSealedCargo(GameTestHelper h){
        if(!Boolean.getBoolean("ccd.remoteDeliveryProbe")){h.succeed();return;}
        try{
            var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
            var slots=new net.neoforged.neoforge.items.ItemStackHandler(9);slots.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var lemon=new ItemStack(MetalPackages.LEMON.get());
            lemon.set(dev.ccd.CopperDynamics.FLUID_CARGO.get(),new FluidCargo(new FluidStack(Fluids.WATER,2500)));
            var boxes=java.util.List.of(FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,3500)),
                CompositePackageItem.containing(slots,java.util.List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000))),lemon);
            for(var box:boxes){
                com.simibubi.create.content.logistics.box.PackageItem.addAddress(box,"CCD-Test");
                com.simibubi.create.content.logistics.box.PackageItem.setOrder(box,777,0,true,0,true,null);
                for(String mod:java.util.List.of("create_mobile_packages","create_biotech")){
                    if(!net.neoforged.fml.ModList.get().isLoaded(mod))continue;
                    player.getInventory().clearContent();
                    Class<?> type=Class.forName(mod.equals("create_mobile_packages")
                        ?"de.theidler.create_mobile_packages.blocks.bee_port.BeePortBlockEntity"
                        :"com.nobodiiiii.createbiotech.content.allay.logistics.courier.AllayCourierHelper");
                    var method=type.getMethod(mod.equals("create_mobile_packages")?"sendPackageToPlayer":"deliverPackageOnly",
                        mod.equals("create_mobile_packages")?Player.class:ServerPlayer.class,ItemStack.class);
                    h.assertTrue((Boolean)method.invoke(null,player,box.copy()),mod+" rejected delivery");
                    h.assertTrue(player.getInventory().contains(box),mod+" lost complete cargo components");
                    boolean exact=false;for(int i=0;i<player.getInventory().getContainerSize();i++)exact|=ItemStack.matches(box,player.getInventory().getItem(i));
                    h.assertTrue(exact,mod+" altered payload/address/order");
                    org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS {} {}",mod,box.getItem());
                }
                if(net.neoforged.fml.ModList.get().isLoaded("cmpackagecouriers")){
                    var targetType=Class.forName("com.kreidev.cmpackagecouriers.CourierTarget");
                    var target=targetType.getConstructor(String.class,net.minecraft.world.entity.Entity.class).newInstance("CCD-Test",player);
                    var planeType=Class.forName("com.kreidev.cmpackagecouriers.plane.CardboardPlane");
                    var plane=planeType.getConstructor(net.minecraft.world.level.Level.class,targetType,ItemStack.class).newInstance(h.getLevel(),target,box.copy());
                    planeType.getMethod("setUnpack",boolean.class).invoke(plane,true);
                    planeType.getMethod("onReachedTarget",net.minecraft.server.MinecraftServer.class).invoke(plane,h.getLevel().getServer());
                    h.assertTrue(!planeType.getField("unpack").getBoolean(plane),"Plane attempted destructive item unpacking");
                    h.assertTrue(ItemStack.matches(box,(ItemStack)planeType.getMethod("getPackage").invoke(plane)),"Plane changed cargo");
                    org.slf4j.LoggerFactory.getLogger("CCD-Remote-Test").info("PASS plane sealed delivery {}",box.getItem());
                }
            }
            player.getInventory().clearContent();h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
}
