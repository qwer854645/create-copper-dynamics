package dev.ccd.logistics;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ccd.content.CompositePackageItem;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.FluidStockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import java.util.ArrayList;
import java.util.List;

/** Bounded direct packing of unassigned cargo. Order fragments remain owned by Create. */
public final class DirectFluidPacking {
    private DirectFluidPacking() {}
    public record Take(int slot,ItemStack stack) {}
    public record Plan(List<Take> inputs,ItemStack output) {}
    public static Plan plan(IItemHandler inventory){
        var items=new ItemStackHandler(PackageItem.SLOTS);
        var fluids=new ArrayList<FluidStack>();
        var takes=new ArrayList<Take>();
        String address=null;
        for(int slot=0;slot<inventory.getSlots();slot++){
            var input=inventory.extractItem(slot,64,true);
            if(input.isEmpty() || input.has(AllDataComponents.PACKAGE_ORDER_DATA)
                || input.getItem() instanceof FluidStockItem || CompositePackageItem.isComposite(input))continue;
            boolean parcel=PackageItem.isPackage(input);
            if(parcel && input.getCount()!=1)continue;
            var nextItems=new ItemStackHandler(PackageItem.SLOTS);
            for(int i=0;i<items.getSlots();i++)nextItems.setStackInSlot(i,items.getStackInSlot(i).copy());
            var nextFluids=new ArrayList<FluidStack>();fluids.forEach(f->nextFluids.add(f.copy()));
            String nextAddress=parcel?PackageItem.getAddress(input):null;
            if(nextAddress!=null && address!=null && !address.equals(nextAddress))continue;
            int count=input.getCount();
            if(FluidPackageItem.isFluidPackage(input)){
                if(!FluidPackageItem.isValid(input))continue;
                var fluid=FluidPackageItem.contents(input);
                var existing=nextFluids.stream().filter(f->FluidStack.isSameFluidSameComponents(f,fluid)).findFirst();
                if(existing.isPresent()){
                    if((long)existing.get().getAmount()+fluid.getAmount()>CompositePackageItem.FLUID_CAPACITY)continue;
                    existing.get().grow(fluid.getAmount());
                }else nextFluids.add(fluid.copy());
                if(nextFluids.size()>CompositePackageItem.MAX_FLUID_TYPES
                    || nextFluids.stream().mapToLong(FluidStack::getAmount).sum()>CompositePackageItem.FLUID_CAPACITY)continue;
            }else if(parcel){
                if(input.getItem().getClass()!=PackageItem.class)continue;
                var contents=PackageItem.getContents(input);boolean fits=true;
                for(int i=0;i<contents.getSlots();i++){
                    var item=contents.getStackInSlot(i);
                    if(PackageItem.isPackage(item)||item.getItem() instanceof FluidStockItem
                        || !ItemHandlerHelper.insertItemStacked(nextItems,item.copy(),false).isEmpty()){fits=false;break;}
                }
                if(!fits)continue;
            }else{
                var rest=ItemHandlerHelper.insertItemStacked(nextItems,input.copy(),false);
                count-=rest.getCount();if(count==0)continue;
            }
            takes.add(new Take(slot,input.copyWithCount(count)));
            items=nextItems;fluids=nextFluids;
            if(nextAddress!=null)address=nextAddress;
        }
        if(takes.isEmpty())return null;
        boolean nonempty=!fluids.isEmpty();
        for(int i=0;i<items.getSlots();i++)nonempty|=!items.getStackInSlot(i).isEmpty();
        if(!nonempty)return null;
        var output=CompositePackageItem.containing(items,fluids);
        if(address!=null)PackageItem.addAddress(output,address);
        return new Plan(List.copyOf(takes),output);
    }
    public static boolean execute(IItemHandler inventory,Plan plan,java.util.function.Consumer<ItemStack> recovery){
        for(var take:plan.inputs()){
            var simulated=inventory.extractItem(take.slot(),take.stack().getCount(),true);
            if(!ItemStack.matches(simulated,take.stack()))return false;
        }
        var extracted=new ArrayList<Take>();
        for(var take:plan.inputs()){
            var actual=inventory.extractItem(take.slot(),take.stack().getCount(),false);
            if(!actual.isEmpty())extracted.add(new Take(take.slot(),actual));
            if(!ItemStack.matches(actual,take.stack())){
                for(var entry:extracted){
                    var rest=inventory.insertItem(entry.slot(),entry.stack(),false);
                    rest=ItemHandlerHelper.insertItemStacked(inventory,rest,false);
                    if(!rest.isEmpty())recovery.accept(rest);
                }
                return false;
            }
        }
        return true;
    }
}
