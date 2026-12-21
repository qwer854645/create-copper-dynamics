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

/** Optional CCB cargo bridge. No CCB classes are resolved when the addon is absent. */
public final class CCBPackageCompat {
    private CCBPackageCompat() {}
    public static boolean active(){return ModList.get().isLoaded("createcraftedbeginning")&&!ModList.get().isLoaded("fluidlogistics");}
    public static boolean fluidComponent(DataComponentType<?> type){
        return type==CopperDynamics.FLUID_CARGO.get()||type==CopperDynamics.COMPOSITE_FLUIDS.get();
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
