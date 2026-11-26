package dev.ccd.compat;

import java.util.ArrayList;
import java.util.List;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import dev.ccd.content.CompositePackageItem;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.FluidStockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Released Improve interfaces are resolved only when the optional integration runs. */
public final class ImproveFluidCompat {
    private ImproveFluidCompat() {}
    public static boolean fluidLogisticsLoaded() {
        return net.neoforged.fml.ModList.get().isLoaded("fluidlogistics");
    }
    public static List<FluidStack> fluids(ItemStack box) {
        var result = new ArrayList<FluidStack>();
        var fluid = FluidPackageItem.contents(box);
        if (!fluid.isEmpty()) result.add(fluid.copy());
        for (var entry : CompositePackageItem.fluids(box)) result.add(entry.copy());
        if(result.isEmpty() && fluidLogisticsLoaded() && !CompositePackageItem.isSealed(box)) {
            try {
                var api=Class.forName("com.yision.fluidlogistics.api.packager.PackageResources");
                var inspection=api.getMethod("inspectPackage",ItemStack.class).invoke(null,box);
                var resources=(List<?>)call(inspection,"resources",new Class<?>[]{});
                var ghosts=Class.forName("com.yision.fluidlogistics.compat.ghost.FluidGhostStacks");
                for(var resource:resources) {
                    var key=(ItemStack)call(resource,"key",new Class<?>[]{});
                    var fluidKey=(FluidStack)ghosts.getMethod("getFluid",ItemStack.class).invoke(null,key);
                    if(!fluidKey.isEmpty())result.add(fluidKey.copyWithAmount((Integer)call(resource,"amount",new Class<?>[]{})));
                }
            }catch(ReflectiveOperationException error){throw new IllegalStateException("Fluid Logistics contents",error);}
        }
        return result;
    }
    public static Object call(Object receiver, String method, Class<?>[] types, Object... args) {
        try { return receiver.getClass().getMethod(method, types).invoke(receiver, args); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Improve bridge: " + method, error); }
    }
    public static Object field(Object receiver, String name) {
        try { return receiver.getClass().getField(name).get(receiver); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Improve bridge: " + name, error); }
    }
    public static Object repackResult(List<BigItemStack> parcels) {
        try {
            return Class.forName("com.molox.createimp.compat.fluidlogistics.FluidResourceRepackCompat$Result")
                .getConstructor(boolean.class, List.class).newInstance(true, parcels);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Improve repack result", error); }
    }
    /** Null means the target is not an Improve warehouse. No cargo is consumed during simulation. */
    public static Boolean unpack(com.simibubi.create.content.logistics.packager.PackagerBlockEntity packager,
        ItemStack box, boolean simulate) {
        if (!net.neoforged.fml.ModList.get().isLoaded("createimp") || packager.getLevel()==null) return null;
        if(packager.getLevel().isClientSide() || packager.animationTicks!=0 || !packager.heldBox.isEmpty())return false;
        var target=packager.targetInventory.getTarget().getConnectedPos();
        var warehouse=packager.getLevel().getBlockEntity(target);
        if (warehouse==null || !warehouse.getClass().getName().equals("com.molox.createimp.block.work_warehouse.WorkWarehouseBlockEntity")) return null;
        if (box.getCount()!=1 || (FluidPackageItem.isFluidPackage(box)&&!FluidPackageItem.isValid(box))
            || (CompositePackageItem.isComposite(box)&&!CompositePackageItem.isValid(box))) return false;
        var storage=field(warehouse,"fluidStorage");
        var preview=call(storage,"copy",new Class<?>[]{});
        var totals=new ArrayList<FluidStack>();
        for(var fluid:fluids(box)) {
            var existing=totals.stream().filter(f->FluidStack.isSameFluidSameComponents(f,fluid)).findFirst();
            if(existing.isPresent())existing.get().grow(fluid.getAmount());else totals.add(fluid.copy());
        }
        for(var fluid:totals) {
            if(!(Boolean)call(warehouse,"matchesFluidDemand",new Class<?>[]{FluidStack.class,int.class},fluid,fluid.getAmount()))return false;
            if((Integer)call(preview,"addFluid",new Class<?>[]{FluidStack.class},fluid.copy())!=0)return false;
        }
        var items=new ArrayList<ItemStack>();var contents=PackageItem.getContents(box);
        for(int slot=0;slot<contents.getSlots();slot++) {
            var item=contents.getStackInSlot(slot);
            if(item.getItem() instanceof FluidStockItem || PackageItem.isPackage(item))return false;
            if(!item.isEmpty())items.add(item.copy());
        }
        try {
            var handler=Class.forName("com.molox.createimp.block.work_warehouse.WorkWarehouseUnpackingHandler").getField("INSTANCE").get(null);
            var unpack=(com.simibubi.create.api.packager.unpacking.UnpackingHandler)handler;
            var data=box.get(AllDataComponents.PACKAGE_ORDER_DATA);
            var context=data==null?null:data.orderContext();
            var side=packager.getBlockState().getValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING);
            if(!unpack.unpack(packager.getLevel(),target,warehouse.getBlockState(),side,items,context,true))return false;
            if(simulate)return true;
            if(!unpack.unpack(packager.getLevel(),target,warehouse.getBlockState(),side,items,context,false))return false;
            for(var fluid:totals) {
                call(storage,"addFluid",new Class<?>[]{FluidStack.class},fluid.copy());
                call(warehouse,"consumeFluidFromDemandList",new Class<?>[]{FluidStack.class,int.class},fluid,fluid.getAmount());
            }
            packager.previouslyUnwrapped=box.copy();packager.animationInward=true;packager.animationTicks=20;packager.notifyUpdate();
            return true;
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Improve warehouse unpack",error);}
    }

    /** Prepare before extraction; keep Improve's recipe grouping and native order completeness. */
    @SuppressWarnings("unchecked")
    public static List<BigItemStack> repack(List<ItemStack> fragments, int order, RandomSource random,
        Object batchHelper, IItemHandler inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            var box = inventory.extractItem(slot, 1, true);
            if (PackageItem.isPackage(box) && PackageItem.getOrderId(box) == order) count++;
        }
        if (count != fragments.size()) return List.of();
        var validator = new dev.ccd.logistics.CompositeRepackageHelper(null);
        int complete = -1;
        for (var box : fragments) {
            var readable=box;
            if(!CompositePackageItem.isSealed(box)&&!fluids(box).isEmpty()) {
                readable=CompositePackageItem.containing(PackageItem.getContents(box),fluids(box));
                PackageItem.addAddress(readable,PackageItem.getAddress(box));
                readable.set(AllDataComponents.PACKAGE_ORDER_DATA,box.get(AllDataComponents.PACKAGE_ORDER_DATA));
            }
            complete = validator.addPackageFragment(readable);
        }
        if (complete != order) return List.of();
        // The CCD helper also rejects duplicate indices, incompatible addresses and invalid cargo.
        if (validator.repack(order, random).isEmpty()) return List.of();
        var summary = new InventorySummary();
        var totals = new ArrayList<FluidStack>();
        PackageOrderWithCrafts context = null;
        for (var box : fragments) {
            var data = box.get(AllDataComponents.PACKAGE_ORDER_DATA);
            if (data.orderContext() != null && !data.orderContext().isEmpty()) context = data.orderContext();
            var items = PackageItem.getContents(box);
            for (int slot = 0; slot < items.getSlots(); slot++) summary.add(items.getStackInSlot(slot));
            for (var fluid : fluids(box)) {
                FluidStack existing = null;
                for (var total : totals) if (FluidStack.isSameFluidSameComponents(total, fluid)) { existing = total; break; }
                if (existing == null) totals.add(fluid.copy());
                else {
                    if ((long) existing.getAmount() + fluid.getAmount() > Integer.MAX_VALUE) return List.of();
                    existing.grow(fluid.getAmount());
                }
            }
        }
        String address = PackageItem.getAddress(fragments.getFirst());
        List<BigItemStack> nativeBoxes = context != null && !context.orderedCrafts().isEmpty()
            ? (List<BigItemStack>) call(batchHelper, "repackBasedOnRecipes",
                new Class<?>[]{InventorySummary.class, PackageOrderWithCrafts.class, String.class, int.class, RandomSource.class},
                summary, context, address, order, random)
            : (List<BigItemStack>) call(batchHelper, "repackPlainMaterials",
                new Class<?>[]{InventorySummary.class, String.class, int.class}, summary, address, order);
        var result = new ArrayList<BigItemStack>();
        for (var entry : nativeBoxes) {
            if (entry.count <= 0 || entry.count > 1000 - result.size()) return List.of();
            for (int n = 0; n < entry.count; n++) result.add(new BigItemStack(entry.stack.copyWithCount(1), 1));
        }
        // Preserve Improve's batch grouping; fluid parcels form additional fragments of the same order.
        for (var total : totals) while (!total.isEmpty()) {
            if (result.size() == 1000) return List.of();
            int amount = Math.min(total.getAmount(), FluidPackageItem.CAPACITY);
            result.add(new BigItemStack(FluidPackageItem.containingFluid(total.copyWithAmount(amount)), 1));
            total.shrink(amount);
        }
        for (int i = 0; i < result.size(); i++) {
            var box = result.get(i).stack;
            var data = box.get(AllDataComponents.PACKAGE_ORDER_DATA);
            PackageItem.addAddress(box, address);
            PackageItem.setOrder(box, order, 0, true, i, i == result.size() - 1,
                data != null && data.orderContext() != null ? data.orderContext() : i == result.size() - 1 ? context : null);
        }
        return result;
    }
}
