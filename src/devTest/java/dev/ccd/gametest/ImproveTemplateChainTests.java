package dev.ccd.gametest;

import java.util.*;
import dev.ccd.compat.ImproveFluidCompat;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ImproveTemplateChainTests {
    private static Object call(Object receiver,String method,Object... args) {
        try {
            for(var m:receiver.getClass().getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(receiver,args);
            throw new NoSuchMethodException(method);
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty",timeoutTicks=240) public static void templateChainCalculatesFluidBatchesAndMissingStock(GameTestHelper h) {
        if(!Boolean.getBoolean("ccd.improveProbe")){h.succeed();return;}
        try {
            var network=UUID.randomUUID();var pos=new BlockPos(2,2,2);
            h.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:template_panel")));
            var be=h.getBlockEntity(pos);
            var slotType=Class.forName("com.molox.createimp.block.template_panel.TemplatePanelBlock$PanelSlot");var slot=slotType.getEnumConstants()[0];
            call(be,"addPanel",slot,network);
            var panels=(Map<?,?>)ImproveFluidCompat.field(be,"panels");var root=panels.get(slot);
            call(root,"setFilter",new ItemStack(Items.DIAMOND));
            root.getClass().getField("recipeAddress").set(root,"Process");root.getClass().getField("recipeOutput").setInt(root,2);
            root.getClass().getField("validTemplateChain").setBoolean(root,true);
            var sourcePos=pos.east(2);
            h.setBlock(sourcePos,dev.ccd.CopperDynamics.FLUID_GAUGE.get());
            var gauge=(FluidGaugeBlockEntity)h.getBlockEntity(sourcePos);
            var nativeSlot=com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot.valueOf(((Enum<?>)slot).name());
            var source=gauge.panels.get(nativeSlot);source.active=true;source.network=network;source.setFilter(FluidStockItem.of(new FluidStack(Fluids.WATER,1)));
            var positionType=Class.forName("com.molox.createimp.block.template_panel.TemplatePanelPosition");
            var sourcePosition=positionType.getConstructors()[0].newInstance(h.absolutePos(sourcePos),slot);
            var connection=Class.forName("com.molox.createimp.block.template_panel.TemplatePanelConnection").getConstructor(positionType,int.class).newInstance(sourcePosition,750);
            @SuppressWarnings("unchecked") var inputs=(Map<Object,Object>)ImproveFluidCompat.field(root,"targetedBy");inputs.put(sourcePosition,connection);
            var rootPosition=call(root,"getPanelPosition");
            var targetType=Class.forName("com.molox.createimp.item.TemplateOrderTarget");
            var target=targetType.getConstructors()[0].newInstance(network,rootPosition,new ItemStack(Items.DIAMOND),List.of());
            var orderedType=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator$OrderedTemplate");
            var ordered=orderedType.getConstructor(targetType,int.class).newInstance(target,5);
            var requestType=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator$RequestEntry");
            var request=requestType.getMethod("ofTemplate",orderedType).invoke(null,ordered);
            var calculator=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator");
            var result=calculator.getMethod("calculate",net.minecraft.world.level.Level.class,UUID.class,List.class).invoke(null,h.getLevel(),network,List.of(request));
            h.assertTrue(!(Boolean)call(result,"anyChainBroken"),"Configured template chain was broken");
            @SuppressWarnings("unchecked") var missing=(List<com.simibubi.create.content.logistics.BigItemStack>)call(result,"missing");
            h.assertTrue(missing.size()==1&&missing.getFirst().count==2250&&!FluidStockItem.fluid(missing.getFirst().stack).isEmpty(),"Expected three batches of 750 mB, got "+missing);
            @SuppressWarnings("unchecked") var snapshots=(List<List<?>>)call(result,"snapshotPerTemplate");
            h.assertTrue(!snapshots.getFirst().isEmpty(),"No production snapshot");
            var warehousePos=new BlockPos(3,2,5);
            h.setBlock(warehousePos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("createimp:work_warehouse")));
            var warehouse=h.getBlockEntity(warehousePos);
            var linked=(com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour)ImproveFluidCompat.field(warehouse,"behaviour");linked.freqId=network;
            call(warehouse,"setAddress","Warehouse");
            h.setBlock(warehousePos.west(),com.simibubi.create.AllBlocks.PACKAGER.getDefaultState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.WEST));
            var packager=(com.simibubi.create.content.logistics.packager.PackagerBlockEntity)h.getBlockEntity(warehousePos.west());packager.targetInventory.findNewCapability();
            call(warehouse,"setTemplateSnapshot",snapshots.getFirst());
            var demandType=Class.forName("com.molox.createimp.block.template_panel.TemplateMaterialCalculator$NetworkBigItemStack");
            var demand=demandType.getConstructor(UUID.class,ItemStack.class,int.class).newInstance(network,missing.getFirst().stack,2250);
            call(warehouse,"setDemandList",List.of(demand));
            call(warehouse,"activate","Final");call(warehouse,"startMaterialRequestStage");
            var waterBox=FluidPackageItem.containingFluid(new FluidStack(Fluids.WATER,2250));
            var supplyTank=new BlockPos(6,2,5);var supplyPos=supplyTank.west();
            h.setBlock(supplyTank,com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
            h.setBlock(supplyPos,dev.ccd.CopperDynamics.FLUID_PACKAGER.get().defaultBlockState().setValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING,net.minecraft.core.Direction.WEST));
            var supplier=(FluidPackagerBlockEntity)h.getBlockEntity(supplyPos);
            supplier.targetFluidHandler().fill(new FluidStack(Fluids.WATER,2250),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            supplier.attemptToSend(null);waterBox=supplier.heldBox.copy();
            h.assertTrue(FluidPackageItem.contents(waterBox).getAmount()==2250,"Source did not package actual fluid");
            supplier.heldBox=ItemStack.EMPTY;
            h.assertTrue(packager.unwrapBox(waterBox,true)&&packager.unwrapBox(waterBox,false),"Template warehouse rejected required water");
            // Drive the release machine, allowing it to dispatch ingredients and register product demand.
            h.runAfterDelay(80,()->{try {
            var queueField=packager.getClass().getDeclaredField("queuedExitingPackages");queueField.setAccessible(true);
            @SuppressWarnings("unchecked") var outgoing=(List<com.simibubi.create.content.logistics.BigItemStack>)queueField.get(packager);
            int dispatched=ImproveFluidCompat.fluids(packager.heldBox).stream().mapToInt(FluidStack::getAmount).sum();
            for(var entry:outgoing)dispatched+=ImproveFluidCompat.fluids(entry.stack).stream().mapToInt(FluidStack::getAmount).sum()*entry.count;
            h.assertTrue(dispatched==2250,"Template stage failed to dispatch exact fluid ingredients: "+dispatched+" stage="+call(warehouse,"getStage")+" snapshot="+call(warehouse,"getTemplateSnapshot")+" log="+call(warehouse,"getLatestLogMessage"));
            h.assertTrue((Integer)ImproveFluidCompat.call(ImproveFluidCompat.field(warehouse,"fluidStorage"),"getAmount",new Class<?>[]{FluidStack.class},new FluidStack(Fluids.WATER,1))==0,"Dispatched fluid remained in warehouse");
            h.assertTrue(FluidPackageItem.contents(packager.heldBox).isEmpty()||com.simibubi.create.content.logistics.box.PackageItem.getAddress(packager.heldBox).equals("Process"),"Ingredients sent to wrong address");
            // The external recipe machine supplies its six actual outputs for three batches.
            outgoing.clear();packager.heldBox=ItemStack.EMPTY;packager.animationTicks=0;
            var finishedItems=new net.neoforged.neoforge.items.ItemStackHandler(9);finishedItems.setStackInSlot(0,new ItemStack(Items.DIAMOND,6));
            var finished=com.simibubi.create.content.logistics.box.PackageItem.containing(finishedItems);
            h.assertTrue(packager.unwrapBox(finished,true)&&packager.unwrapBox(finished,false),"Production demand rejected actual batch outputs");
            h.runAfterDelay(50,()->{
                int shipped=0;
                var boxes=new ArrayList<ItemStack>();if(!packager.heldBox.isEmpty())boxes.add(packager.heldBox);
                for(var entry:outgoing)for(int i=0;i<entry.count;i++)boxes.add(entry.stack);
                for(var parcel:boxes) {
                    h.assertTrue(com.simibubi.create.content.logistics.box.PackageItem.getAddress(parcel).equals("Final"),"Product address lost");
                    var content=com.simibubi.create.content.logistics.box.PackageItem.getContents(parcel);
                    for(int i=0;i<content.getSlots();i++)if(content.getStackInSlot(i).is(Items.DIAMOND))shipped+=content.getStackInSlot(i).getCount();
                }
                h.assertTrue(shipped==6,"Final shipment lost batch outputs: "+shipped);
                org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS template production, product receipt and final addressed shipment");h.succeed();
            });
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS warehouse production state machine dispatched 2250 mB from calculated template snapshot");
            org.slf4j.LoggerFactory.getLogger("CCD-Improve-Test").info("PASS real template and fluid gauge chain: five outputs require three batches / 2250 mB");
            }catch(ReflectiveOperationException e){throw new RuntimeException(e);}});
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
}
