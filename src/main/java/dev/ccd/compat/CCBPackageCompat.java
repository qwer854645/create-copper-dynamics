package dev.ccd.compat;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ccd.CopperDynamics;
import dev.ccd.content.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Public entry point for optional CCB cargo compatibility. Implementation helpers
 * live in compat.ccb; callers do not need to depend on those internal classes.
 * No CCB classes are resolved when the addon is absent. */
public final class CCBPackageCompat {
    private CCBPackageCompat() {}
    public static boolean active(){return ModList.get().isLoaded("createcraftedbeginning")&&!ModList.get().isLoaded("fluidlogistics");}
    public static boolean fluidComponent(DataComponentType<?> type){
        return type==CopperDynamics.FLUID_CARGO.get()||type==CopperDynamics.COMPOSITE_FLUIDS.get();
    }
    public static boolean hasFluidComponent(ItemStack box){
        return box.has(CopperDynamics.FLUID_CARGO.get())||box.has(CopperDynamics.COMPOSITE_FLUIDS.get());
    }
    /** Refuse ambiguous/oversized fluid representations before any output is planned. */
    public static boolean validFluidCargo(ItemStack box){
        if(!hasFluidComponent(box))return true;
        if(box.getCount()!=1||!PackageItem.isPackage(box))return false;
        var single=box.get(CopperDynamics.FLUID_CARGO.get());
        var mixed=box.get(CopperDynamics.COMPOSITE_FLUIDS.get());
        if(single!=null&&mixed!=null)return false;
        return single!=null||mixed.entries().stream().mapToLong(e->e.fluid().getAmount()).sum()<=CompositePackageItem.FLUID_CAPACITY;
    }
    public static boolean hasCrafts(ItemStack box){
        var context=PackageItem.getOrderContext(box);
        return context!=null&&!context.orderedCrafts().isEmpty();
    }
    public static boolean validRepackInputs(int order,List<ItemStack> boxes){
        if(order==-1||boxes.isEmpty()||boxes.size()>1000)return false;
        var positions=new java.util.HashSet<Long>();String address=null;
        com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts context=null;
        for(var box:boxes){
            if(box.getCount()!=1||!PackageItem.isPackage(box)||!validFluidCargo(box))return false;
            var data=box.get(AllDataComponents.PACKAGE_ORDER_DATA);
            if(data==null||data.orderId()!=order||data.linkIndex()<0||data.fragmentIndex()<0||data.fragmentIndex()>=1000)return false;
            if(!positions.add(((long)data.linkIndex()<<32)|Integer.toUnsignedLong(data.fragmentIndex())))return false;
            var current=PackageItem.getAddress(box);
            if(address!=null&&!address.equals(current))return false;address=current;
            var next=data.orderContext();
            if(next!=null&&(!next.isEmpty()||!next.orderedCrafts().isEmpty())){
                if(context!=null&&!context.equals(next))return false;context=next;
            }
            var items=PackageItem.getContents(box);
            for(int i=0;i<items.getSlots();i++){
                var item=items.getStackInSlot(i);
                if(PackageItem.isPackage(item)||item.getItem() instanceof FluidStockItem)return false;
            }
        }
        return true;
    }
    /** Exact forwarding is intentional for recipe orders: neither addon may reinterpret
     * the other's virtual ingredients or split its per-craft delivery context. */
    public static List<com.simibubi.create.content.logistics.BigItemStack> preserveRecipeOrder(List<ItemStack> boxes){
        return boxes.stream().map(box->new com.simibubi.create.content.logistics.BigItemStack(box.copy(),1)).toList();
    }
    /** CCB balloons may carry CCD components without being a CCD item subclass. */
    public static List<FluidStack> fluids(ItemStack box){
        if(!PackageItem.isPackage(box)||box.getCount()!=1)return List.of();
        var single=box.get(CopperDynamics.FLUID_CARGO.get());
        var mixed=box.get(CopperDynamics.COMPOSITE_FLUIDS.get());
        // Two fluid representations on one carrier are ambiguous, not additive.
        if(single!=null&&mixed!=null)return List.of();
        if(single!=null)return single.fluid().isEmpty()?List.of():List.of(single.fluid());
        return mixed==null?List.of():mixed.entries().stream().map(FluidCargo::fluid).toList();
    }
    public static void removeFluid(ItemStack box){box.remove(CopperDynamics.FLUID_CARGO.get());box.remove(CopperDynamics.COMPOSITE_FLUIDS.get());}
    public static ItemStack withoutGas(ItemStack box){
        var copy=box.copy();
        for(String name:List.of("balloon_gas","balloon_mixture")){
            var type=BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",name));
            if(type!=null)copy.remove(type);
        }
        return copy;
    }
    /** CCB owns gas packing limits and distribution; CCD owns only fluid packing. */
    public static List<com.simibubi.create.content.logistics.BigItemStack> repack(int order,List<ItemStack> boxes,long limit,net.minecraft.util.RandomSource random){
        if(!active())return List.of();
        if(!validRepackInputs(order,boxes))return List.of();
        if(boxes.stream().anyMatch(CCBPackageCompat::hasCrafts))return preserveRecipeOrder(boxes);
        try{
            String base="net.ty.createcraftedbeginning.content.airtights.";
            var cargo=Class.forName(base+"balloon.GasPackageCargo");
            var contents=Class.forName(base+"balloon.BalloonContents");
            var candidate=Class.forName(base+"gaspackager.gasrepackager.GasRepackagerScan$Candidate");
            var candidates=new ArrayList<Object>();
            var constructor=candidate.getConstructor(int.class,ItemStack.class,contents);
            for(int i=0;i<boxes.size();i++)candidates.add(constructor.newInstance(i,boxes.get(i).copy(),cargo.getMethod("read",ItemStack.class).invoke(null,boxes.get(i))));
            var outputs=Class.forName(base+"gaspackager.gasrepackager.GasRepackagerOutputs");
            Object result=outputs.getMethod("createMixedOrderOutput",int.class,List.class,long.class,net.minecraft.util.RandomSource.class).invoke(null,order,candidates,limit,random);
            @SuppressWarnings("unchecked") var packages=(List<com.simibubi.create.content.logistics.BigItemStack>)result.getClass().getMethod("packages").invoke(result);
            return packages;
        }catch(ReflectiveOperationException error){throw new IllegalStateException("CCB mixed repacking contract changed",error);}
    }
    public static long gasPackingPressure(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos){
        try{
            if(level!=null)return (long)Class.forName("net.ty.createcraftedbeginning.content.airtights.balloon.BalloonPressureSemantics")
                .getMethod("ambientPressurePa",net.minecraft.world.level.Level.class,net.minecraft.core.BlockPos.class).invoke(null,level,pos);
            return 101325L; // Standard atmosphere for detached planning/tests, not a gas quantity.
        }
        catch(ReflectiveOperationException error){return 0;}
    }
    /** Ask CCB to create its native gas carrier before any fluid/item transfer starts. */
    public static ItemStack gasOnly(ItemStack box){
        if(!active()||!hasGas(box))return ItemStack.EMPTY;
        try{
            var cargo=Class.forName("net.ty.createcraftedbeginning.content.airtights.balloon.GasPackageCargo");
            var result=(ItemStack)cargo.getMethod("createGasOnlyBalloon",ItemStack.class).invoke(null,box.copy());
            if(result.isEmpty()||!hasGas(result))return ItemStack.EMPTY;
            // CCB's standalone extraction deliberately removes order data. Preserve it
            // for this machine's forwarded remainder, not for manually recovered cargo.
            if(box.has(AllDataComponents.PACKAGE_ORDER_DATA))result.set(AllDataComponents.PACKAGE_ORDER_DATA,box.get(AllDataComponents.PACKAGE_ORDER_DATA));
            return result;
        }catch(ReflectiveOperationException error){
            return ItemStack.EMPTY; // Unsupported versions must refuse before consuming anything.
        }
    }
    /** Normalize a CCB carrier to CCD's existing validated item/fluid delivery path. */
    public static ItemStack fluidAndItems(ItemStack box){
        var fluids=fluids(box);if(fluids.isEmpty())return ItemStack.EMPTY;
        try{
            var result=CompositePackageItem.containing(PackageItem.getContents(box),fluids);
            PackageItem.addAddress(result,PackageItem.getAddress(box));
            if(box.has(AllDataComponents.PACKAGE_ORDER_DATA))result.set(AllDataComponents.PACKAGE_ORDER_DATA,box.get(AllDataComponents.PACKAGE_ORDER_DATA));
            return result;
        }catch(IllegalArgumentException error){return ItemStack.EMPTY;}
    }
    public static ItemStack fluidOnly(ItemStack box){
        var fluids=fluids(box);if(fluids.isEmpty())return ItemStack.EMPTY;
        var result=fluids.size()==1?FluidPackageItem.containingFluid(fluids.getFirst())
            :CompositePackageItem.containing(new net.neoforged.neoforge.items.ItemStackHandler(PackageItem.SLOTS),fluids);
        PackageItem.addAddress(result,PackageItem.getAddress(box));
        if(box.has(AllDataComponents.PACKAGE_ORDER_DATA))result.set(AllDataComponents.PACKAGE_ORDER_DATA,box.get(AllDataComponents.PACKAGE_ORDER_DATA));
        return result;
    }
    public static boolean transfer(ItemStack box,IFluidHandler target,IFluidHandler.FluidAction action){
        var fluids=fluids(box);if(fluids.isEmpty()||target==null)return false;
        // CCB supports partial delivery. Keep exact execution remainders on its owned copy;
        // a simulation must never alter either the carrier or the target.
        if(action.simulate())return fluids.stream().anyMatch(f->target.fill(f.copy(),action)>0);
        boolean changed=false;var remaining=new ArrayList<FluidStack>();
        for(var fluid:fluids){
            var rest=FluidTransfers.fillAndKeepRemainder(target,fluid);
            changed|=rest.getAmount()!=fluid.getAmount();if(!rest.isEmpty())remaining.add(rest);
        }
        if(changed){
            boolean single=box.has(CopperDynamics.FLUID_CARGO.get());
            removeFluid(box);
            if(!remaining.isEmpty()){
                if(single)box.set(CopperDynamics.FLUID_CARGO.get(),new FluidCargo(remaining.getFirst()));
                else box.set(CopperDynamics.COMPOSITE_FLUIDS.get(),new CompositeFluids(remaining.stream().map(FluidCargo::new).toList()));
            }
        }
        return changed;
    }
    public static boolean hasGas(ItemStack box){
        if(!ModList.get().isLoaded("createcraftedbeginning"))return false;
        // Presence is deliberately conservative: unknown or invalid gas must not be discarded.
        for(String name:List.of("balloon_gas","balloon_mixture")){
            var type=BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",name));
            if(type!=null&&box.has(type))return true;
        }
        return false;
    }
}
