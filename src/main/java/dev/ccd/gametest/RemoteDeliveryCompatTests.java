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
