package dev.ccd.gametest;

import java.util.*;
import dev.ccd.compat.ImproveFluidCompat;
import dev.ccd.content.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import com.simibubi.create.content.logistics.box.PackageItem;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ImproveCompatTests {
    @GameTest(template="empty") public static void fluidLogisticsMixedSourceOrderPreservesBothPayloads(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")||!ImproveFluidCompat.fluidLogisticsLoaded()){h.succeed();return;}
        try {
            var water=new FluidStack(Fluids.WATER,1700);
            var externalToken=(ItemStack)Class.forName("com.yision.fluidlogistics.compat.ghost.FluidGhostStacks").getMethod("fromFluid",FluidStack.class).invoke(null,water);
            var helper=Class.forName("com.molox.createimp.compat.fluidlogistics.TemplateFluidDisplayHelper");
            var normalized=(ItemStack)helper.getMethod("normalizeFluidDisplay",ItemStack.class).invoke(null,externalToken);
            h.assertTrue(ItemStack.isSameItemSameComponents(normalized,FluidStockItem.of(water)),"Same fluid has different Improve identity");
            var external=(ItemStack)helper.getMethod("createFluidPackageBox",FluidStack.class).invoke(null,water);
            h.assertTrue(!(external.getItem() instanceof FluidPackageItem),"Test did not create external package");
            var own=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,2300));
            PackageItem.addAddress(own,"Mixed");PackageItem.addAddress(external,"Mixed");
            PackageItem.setOrder(own,991,0,true,0,false,null);PackageItem.setOrder(external,991,0,true,1,true,null);
            var pos=new net.minecraft.core.BlockPos(2,2,2);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:batch_repackager")));
            var machine=h.getBlockEntity(pos);var input=new ItemStackHandler(2);input.setStackInSlot(0,own);input.setStackInSlot(1,external);
            var attempt=machine.getClass().getDeclaredMethod("attemptToRepackage",net.neoforged.neoforge.items.IItemHandler.class);attempt.setAccessible(true);attempt.invoke(machine,input);
            var queued=machine.getClass().getSuperclass().getDeclaredField("queuedExitingPackages");queued.setAccessible(true);
            @SuppressWarnings("unchecked") var output=(List<com.simibubi.create.content.logistics.BigItemStack>)queued.get(machine);
            int total=0;for(var entry:output)for(var fluid:ImproveFluidCompat.fluids(entry.stack))total+=fluid.getAmount()*entry.count;
            h.assertTrue(total==4000&&input.getStackInSlot(0).isEmpty()&&input.getStackInSlot(1).isEmpty(),"Mixed source order lost cargo or stalled: "+total);
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS Fluid Logistics and CCD mixed order: 1700 + 2300 = 4000 mB");h.succeed();
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty") public static void warehouseFullStorageAndChangedDemandRejectWholeParcel(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")){h.succeed();return;}
        try {
            var pos=new net.minecraft.core.BlockPos(3,2,2);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:work_warehouse")));
            var warehouse=h.getBlockEntity(pos);
            h.setBlock(pos.west(),com.simibubi.create.AllBlocks.PACKAGER.getDefaultState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.WEST));
            var packager=(com.simibubi.create.content.logistics.packager.PackagerBlockEntity)h.getBlockEntity(pos.west());packager.targetInventory.findNewCapability();
            var ctor=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator$NetworkBigItemStack").getConstructor(UUID.class,ItemStack.class,int.class);
            var water=new FluidStack(Fluids.WATER,500);
            var slots=new ItemStackHandler(9);slots.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var box=CompositePackageItem.containing(slots,List.of(water));var original=box.copy();
            var demands=List.of(ctor.newInstance(UUID.randomUUID(),FluidStockItem.of(water),500),ctor.newInstance(UUID.randomUUID(),new ItemStack(Items.DIAMOND),3));
            ImproveFluidCompat.call(warehouse,"setDemandList",new Class<?>[]{List.class},demands);
            var items=(ItemStackHandler)ImproveFluidCompat.field(warehouse,"storage");
            for(int i=0;i<items.getSlots();i++)items.setStackInSlot(i,new ItemStack(Items.COBBLESTONE,items.getSlotLimit(i)));
            var before=warehouse.saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(!packager.unwrapBox(box,true)&&!packager.unwrapBox(box,false),"Full item storage accepted mixed parcel");
            h.assertTrue(before.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess()))&&ItemStack.matches(box,original),"Full storage consumed part of parcel");
            for(int i=0;i<items.getSlots();i++)items.setStackInSlot(i,ItemStack.EMPTY);
            var storage=ImproveFluidCompat.field(warehouse,"fluidStorage");
            int fluidSlots=(Integer)ImproveFluidCompat.call(storage,"getSlots",new Class<?>[]{});
            for(int i=0;i<fluidSlots;i++) {
                var fluid=new FluidStack(Fluids.LAVA,1);fluid.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Variant "+i));
                ImproveFluidCompat.call(storage,"addFluid",new Class<?>[]{FluidStack.class},fluid);
            }
            before=warehouse.saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(!packager.unwrapBox(box,true)&&!packager.unwrapBox(box,false),"Full fluid storage accepted new fluid");
            h.assertTrue(before.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess())),"Full fluid storage changed items or demand");
            ImproveFluidCompat.call(storage,"clear",new Class<?>[]{});
            h.assertTrue(packager.unwrapBox(box,true),"Unblocked warehouse rejected simulation");
            ImproveFluidCompat.call(warehouse,"setDemandList",new Class<?>[]{List.class},List.of());
            before=warehouse.saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(!packager.unwrapBox(box,false),"Cancelled demand accepted parcel after simulation");
            h.assertTrue(before.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess()))&&ItemStack.matches(box,original),"Changed demand lost cargo");
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS warehouse full item/fluid slots and cancelled demand preserve complete parcel");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void sharedTankArrivalConsumesNetworkPromiseOnce(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")){h.succeed();return;}
        var tank=new net.minecraft.core.BlockPos(3,2,3);
        h.setBlock(tank,dev.ccd.CopperDynamics.SMART_FLUID_TANK.get());
        h.setBlock(tank.west(),dev.ccd.CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.WEST));
        h.setBlock(tank.east(),dev.ccd.CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.EAST));
        h.runAfterDelay(3,()->{
            try {
                var a=(FluidPackagerBlockEntity)h.getBlockEntity(tank.west());var b=(FluidPackagerBlockEntity)h.getBlockEntity(tank.east());
                var network=UUID.randomUUID();
                for(var pos:List.of(tank.west().above(),tank.east().above())) {
                    h.setBlock(pos,com.simibubi.create.AllBlocks.STOCK_LINK.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
                    var link=(com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity)h.getBlockEntity(pos);link.behaviour.freqId=network;
                    h.assertTrue(link.getPackager()==(pos.equals(tank.west().above())?a:b),"Link did not target packager");
                }
                var token=FluidStockItem.of(new FluidStack(Fluids.WATER,1));
                com.simibubi.create.Create.LOGISTICS.linkAdded(network,net.minecraft.core.GlobalPos.of(h.getLevel().dimension(),h.absolutePos(tank.west().above())),UUID.randomUUID());
                var queue=com.simibubi.create.Create.LOGISTICS.getQueuedPromises(network);
                queue.add(new com.simibubi.create.content.logistics.packagerLink.RequestPromise(new com.simibubi.create.content.logistics.BigItemStack(token,4000)));
                var before=new com.simibubi.create.content.logistics.packager.InventorySummary();
                var after=new com.simibubi.create.content.logistics.packager.InventorySummary();after.add(token,1000);
                var notify=FluidPackagerBlockEntity.class.getDeclaredMethod("notifyFluidArrivals",before.getClass(),before.getClass());notify.setAccessible(true);
                notify.invoke(a,before,after);notify.invoke(b,before,after);
                h.assertTrue(queue.getTotalPromisedAndRemoveExpired(token,10000)==3000,"Shared arrival deducted twice");
                notify.invoke(a,after,before);notify.invoke(b,after,before);
                notify.invoke(b,before,after);notify.invoke(a,before,after);
                h.assertTrue(queue.getTotalPromisedAndRemoveExpired(token,10000)==2000,"Refill was missed or counted twice");
                queue.forceClear(token);
                org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS shared tank arrival and refill deduct promises once");h.succeed();
            }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
        });
    }
    @GameTest(template="empty") public static void releasedWarehouseMixedCargoSimulationAndReload(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")){h.succeed();return;}
        try {
            var pos=new net.minecraft.core.BlockPos(3,2,2);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:work_warehouse")));
            var warehouse=h.getBlockEntity(pos);
            var packPos=pos.west();
            h.setBlock(packPos,com.simibubi.create.AllBlocks.PACKAGER.getDefaultState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.WEST));
            var packager=(com.simibubi.create.content.logistics.packager.PackagerBlockEntity)h.getBlockEntity(packPos);
            packager.targetInventory.findNewCapability();
            var demandType=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator$NetworkBigItemStack");
            var ctor=demandType.getConstructor(UUID.class,ItemStack.class,int.class);
            var network=UUID.randomUUID();
            var water=new FluidStack(Fluids.WATER,2500);var lava=new FluidStack(Fluids.LAVA,1000);
            var demands=List.of(ctor.newInstance(network,FluidStockItem.of(water),2500),ctor.newInstance(network,FluidStockItem.of(lava),1000),ctor.newInstance(network,new ItemStack(Items.DIAMOND),3));
            ImproveFluidCompat.call(warehouse,"setDemandList",new Class<?>[]{List.class},demands);
            var slots=new ItemStackHandler(9);slots.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var box=CompositePackageItem.containing(slots,List.of(water,lava));
            var before=warehouse.saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(packager.unwrapBox(box,true),"Warehouse rejected simulated mixed delivery");
            h.assertTrue(before.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess())),"Simulation changed warehouse");
            h.assertTrue(packager.unwrapBox(box,false),"Warehouse rejected mixed delivery");
            var storage=ImproveFluidCompat.field(warehouse,"fluidStorage");
            h.assertTrue((Integer)ImproveFluidCompat.call(storage,"getAmount",new Class<?>[]{FluidStack.class},water)==2500,"Water not stored");
            h.assertTrue((Integer)ImproveFluidCompat.call(storage,"getAmount",new Class<?>[]{FluidStack.class},lava)==1000,"Lava not stored");
            var items=(net.neoforged.neoforge.items.IItemHandler)ImproveFluidCompat.field(warehouse,"storage");int diamonds=0;
            for(int i=0;i<items.getSlots();i++)if(items.getStackInSlot(i).is(Items.DIAMOND))diamonds+=items.getStackInSlot(i).getCount();
            h.assertTrue(diamonds==3,"Items not stored exactly once");
            var saved=warehouse.saveWithFullMetadata(h.getLevel().registryAccess());
            warehouse.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(saved.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess())),"Reload changed warehouse cargo");
            packager.animationTicks=0;
            h.assertTrue(!packager.unwrapBox(box,true),"Satisfied warehouse accepted excess cargo");
            h.assertTrue(saved.equals(warehouse.saveWithFullMetadata(h.getLevel().registryAccess())),"Rejected delivery changed warehouse");
            var inject=warehouse.getClass().getDeclaredMethod("injectFluidPackage",com.simibubi.create.content.logistics.packager.PackagerBlockEntity.class,FluidStack.class,String.class);inject.setAccessible(true);
            packager.heldBox=ItemStack.EMPTY;
            inject.invoke(null,packager,water,"Return");
            h.assertTrue(ImproveFluidCompat.fluids(packager.heldBox).stream().mapToInt(FluidStack::getAmount).sum()==2500&&PackageItem.getAddress(packager.heldBox).equals("Return"),"Warehouse shipment did not create real addressed fluid cargo");
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS warehouse mixed cargo simulation, demand, storage and reload");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    private static Object display(String name,Class<?> type,Object value) throws ReflectiveOperationException {
        return Class.forName("com.molox.createimp.compat.fluidlogistics.TemplateFluidDisplayHelper").getMethod(name,type).invoke(null,value);
    }
    @GameTest(template="empty") public static void releasedImproveFluidIdentityAndBatchPreserveCargo(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")){h.succeed();return;}
        try {
            var water=new FluidStack(Fluids.WATER,6500);
            var token=FluidStockItem.of(water);
            h.assertTrue((Boolean)display("isVirtualFluidDisplay",ItemStack.class,token),"CCD token not recognized");
            h.assertTrue(FluidStack.isSameFluidSameComponents(water,(FluidStack)display("getFluid",ItemStack.class,token)),"Fluid identity changed");
            h.assertTrue(display("createVirtualFluidGhostStack",FluidStack.class,water) instanceof ItemStack,"Token creation failed");
            var helper=Class.forName("com.molox.createimp.compat.fluidlogistics.TemplateFluidDisplayHelper");
            h.assertTrue((Integer)helper.getMethod("adjustFluidAmount",int.class,boolean.class,boolean.class,boolean.class,int.class,int.class).invoke(null,2500,true,false,false,0,10000)==3500,"Fluid amount was adjusted as item count");
            var slots=new ItemStackHandler(9);slots.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            var mixed=CompositePackageItem.containing(slots,List.of(new FluidStack(Fluids.WATER,2500),new FluidStack(Fluids.LAVA,1000)));
            var copper=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,4000));
            PackageItem.addAddress(mixed,"Improve");PackageItem.addAddress(copper,"Improve");
            PackageItem.setOrder(mixed,712,0,true,0,false,null);PackageItem.setOrder(copper,712,0,true,1,true,null);
            var pos=new net.minecraft.core.BlockPos(2,2,2);
            var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:batch_repackager"));
            h.setBlock(pos,block);var machine=h.getBlockEntity(pos);
            var input=new ItemStackHandler(3);input.setStackInSlot(0,mixed.copy());input.setStackInSlot(1,copper.copy());
            var attempt=machine.getClass().getDeclaredMethod("attemptToRepackage",net.neoforged.neoforge.items.IItemHandler.class);attempt.setAccessible(true);
            attempt.invoke(machine,input);
            h.assertTrue(input.getStackInSlot(0).isEmpty()&&input.getStackInSlot(1).isEmpty(),"Complete order was not consumed");
            var queueField=machine.getClass().getSuperclass().getDeclaredField("queuedExitingPackages");queueField.setAccessible(true);
            @SuppressWarnings("unchecked") var output=(List<com.simibubi.create.content.logistics.BigItemStack>)queueField.get(machine);
            int waterAmount=0,lavaAmount=0,diamonds=0;
            for(var entry:output) {
                h.assertTrue(PackageItem.getAddress(entry.stack).equals("Improve"),"Address lost");
                for(var fluid:ImproveFluidCompat.fluids(entry.stack)) {
                    if(fluid.getFluid()==Fluids.WATER)waterAmount+=fluid.getAmount()*entry.count;
                    if(fluid.getFluid()==Fluids.LAVA)lavaAmount+=fluid.getAmount()*entry.count;
                }
                var contents=PackageItem.getContents(entry.stack);
                for(int slot=0;slot<contents.getSlots();slot++)if(contents.getStackInSlot(slot).is(Items.DIAMOND))diamonds+=contents.getStackInSlot(slot).getCount()*entry.count;
            }
            h.assertTrue(waterAmount==6500&&lavaAmount==1000&&diamonds==3,"Repack changed totals: "+waterAmount+"/"+lavaAmount+"/"+diamonds);
            // Extra same-order input must not be removed by Improve's broad extraction loop.
            input.setStackInSlot(0,mixed.copy());input.setStackInSlot(1,copper.copy());input.setStackInSlot(2,copper.copy());
            attempt.invoke(machine,input);
            h.assertTrue(ItemStack.matches(input.getStackInSlot(0),mixed)&&ItemStack.matches(input.getStackInSlot(2),copper),"Duplicate input consumed");
            input.setStackInSlot(1,ItemStack.EMPTY);input.setStackInSlot(2,ItemStack.EMPTY);
            attempt.invoke(machine,input);
            h.assertTrue(ItemStack.matches(input.getStackInSlot(0),mixed),"Incomplete order consumed");
            var ordinary=PackageItem.containing(new ItemStackHandler(9));
            PackageItem.setOrder(ordinary,712,0,true,0,true,null);
            input.setStackInSlot(0,ordinary);input.setStackInSlot(1,copper.copy());
            attempt.invoke(machine,input);
            h.assertTrue(ItemStack.matches(input.getStackInSlot(1),copper),"Early ordinary completion consumed unseen fluid parcel");
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS released Improve batch totals and duplicate rejection");h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
}
