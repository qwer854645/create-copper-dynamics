package dev.ccd.logistics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import dev.ccd.content.CompositePackageItem;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.FluidStockItem;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Native completeness checking and inventory scanning stay in Create. This helper
 * only replaces content repacking for complete orders containing CCD fluid cargo. */
public final class CompositeRepackageHelper extends PackageRepackageHelper {
    @Nullable private final RepackagerBlockEntity owner;
    private final Map<Integer, List<BigItemStack>> prepared = new HashMap<>();
    private final Set<Integer> blocked = new HashSet<>();
    private final Map<Integer,List<ItemStack>> gasFragments=new HashMap<>();
    private String problem = "ready";
    public String problem() { return problem; }
    private List<BigItemStack> fail(String reason) { problem=reason;return List.of(); }
    public CompositeRepackageHelper(@Nullable RepackagerBlockEntity owner) { this.owner = owner; }
    @Override public void clear() { super.clear(); prepared.clear(); blocked.clear();gasFragments.clear();problem="ready"; }

    @Override public boolean isFragmented(ItemStack box){
        // CCB's global helper treats gas as pass-through. Only this dedicated
        // machine must collect its ordered gas fragments before producing output.
        if(dev.ccd.compat.CCBPackageCompat.active()&&dev.ccd.compat.CCBPackageCompat.hasGas(box))
            return PackageItem.getOrderId(box)!=-1;
        return super.isFragmented(box);
    }

    @Override public int addPackageFragment(ItemStack box) {
        if(!dev.ccd.CCDFeatures.enabled("fluid_repackager")||!dev.ccd.CCDFeatures.enabled("composite_package"))return -1;
        int order = PackageItem.getOrderId(box);
        if (order == -1 || blocked.contains(order)) return -1;
        boolean gas=dev.ccd.compat.CCBPackageCompat.hasGas(box);
        if(!dev.ccd.compat.CCBPackageCompat.validFluidCargo(box)){problem="invalid";blocked.add(order);return -1;}
        if(gas&&!dev.ccd.compat.CCBPackageCompat.active()){problem="invalid";blocked.add(order);return -1;}
        gasFragments.computeIfAbsent(order,ignored->new ArrayList<>()).add(box.copy());
        if(!gas&&dev.ccd.compat.CCBPackageCompat.active()&&dev.ccd.compat.CCBPackageCompat.hasFluidComponent(box)
            &&!CompositePackageItem.isSealed(box)){
            box=dev.ccd.compat.CCBPackageCompat.fluidAndItems(box);
            if(box.isEmpty()){problem="invalid";blocked.add(order);return -1;}
        }
        if(gas){
            var copy=dev.ccd.compat.CCBPackageCompat.withoutGas(box);
            var fluids=dev.ccd.compat.CCBPackageCompat.fluids(copy);
            if(!fluids.isEmpty())copy=dev.ccd.compat.CCBPackageCompat.fluidAndItems(copy);
            else{
                var normalized=PackageItem.containing(PackageItem.getContents(copy));
                normalized.applyComponents(copy.getComponentsPatch());copy=normalized;
            }
            if(copy.isEmpty()){problem="invalid";blocked.add(order);return -1;}
            box=copy;
        }
        int completed = super.addPackageFragment(box);
        List<ItemStack> fragments = collectedPackages.get(order);
        var originals=gasFragments.get(order);
        if(originals.stream().anyMatch(dev.ccd.compat.CCBPackageCompat::hasGas)){
            if(completed==-1)return -1;
            if(!readable(fragments)||owner!=null&&!inventoryMatches(order,originals.size())){blocked.add(order);problem="invalid";return -1;}
            var output=dev.ccd.compat.CCBPackageCompat.repack(order,originals,dev.ccd.compat.CCBPackageCompat.gasPackingPressure(owner==null?null:owner.getLevel(),owner==null?net.minecraft.core.BlockPos.ZERO:owner.getBlockPos()),owner==null?RandomSource.create(0):owner.getLevel().random);
            if(output.isEmpty()){blocked.add(order);problem="capacity";return -1;}
            if(owner!=null){
                owner.updateSignAddress();
                if(!owner.signBasedAddress.isBlank())for(var entry:output)PackageItem.addAddress(entry.stack,owner.signBasedAddress);
            }
            problem="ready";
            prepared.put(order,output);return completed;
        }
        boolean hasFluids = fragments != null && fragments.stream().anyMatch(CompositePackageItem::isSealed);
        if (!hasFluids) {
            if (completed != -1 && owner != null && hasUnscannedFluid(order)) { problem="unscanned";blocked.add(order); return -1; }
            return completed;
        }
        if (!readable(fragments)) { problem="invalid";blocked.add(order); return -1; }
        if (completed == -1) {if(!blocked.isEmpty())return -1;problem="incomplete";return -1;}
        // The native machine removes all matching-order input parcels after repack().
        // Refuse extra or duplicate parcels which its early completion scan did not see.
        if (owner != null && !inventoryMatches(order, fragments.size())) { problem="unscanned";blocked.add(order); return -1; }
        List<BigItemStack> result = prepare(order, fragments);
        if (result.isEmpty()) {if(problem.equals("ready")||problem.equals("incomplete"))problem="invalid";blocked.add(order); return -1; }
        if (owner != null) {
            owner.updateSignAddress();
            if (!owner.signBasedAddress.isBlank())
                for (BigItemStack parcel : result) PackageItem.addAddress(parcel.stack, owner.signBasedAddress);
        }
        prepared.put(order, result);
        if(blocked.isEmpty())problem="ready";
        return completed;
    }

    private boolean inventoryMatches(int order, int expected) {
        var inventory = owner.targetInventory.getInventory();
        if (inventory == null) return false;
        int count = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack parcel = inventory.extractItem(i, 1, true);
            if (PackageItem.isPackage(parcel) && PackageItem.getOrderId(parcel) == order) count++;
        }
        return count == expected;
    }
    private boolean hasUnscannedFluid(int order) {
        var inventory = owner.targetInventory.getInventory();
        if (inventory == null) return false;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack parcel = inventory.extractItem(i, 1, true);
            if ((CompositePackageItem.isSealed(parcel)||dev.ccd.compat.CCBPackageCompat.hasGas(parcel)||dev.ccd.compat.CCBPackageCompat.hasFluidComponent(parcel))
                && PackageItem.getOrderId(parcel) == order) return true;
        }
        return false;
    }

    private static boolean readable(List<ItemStack> fragments) {
        String address = null;
        Set<Long> indices = new HashSet<>();
        for (ItemStack parcel : fragments) {
            if (FluidPackageItem.isFluidPackage(parcel)) {
                if (!FluidPackageItem.isValid(parcel)) return false;
            } else if (CompositePackageItem.isComposite(parcel)) {
                if (!CompositePackageItem.isValid(parcel)) return false;
            } else if (parcel.getItem().getClass() != PackageItem.class) return false;
            String current = PackageItem.getAddress(parcel);
            if (address != null && !address.equals(current)) return false;
            address = current;
            var data = parcel.get(AllDataComponents.PACKAGE_ORDER_DATA);
            if (data == null || data.linkIndex() < 0 || data.fragmentIndex() < 0) return false;
            long key = ((long) data.linkIndex() << 32) | Integer.toUnsignedLong(data.fragmentIndex());
            if (!indices.add(key)) return false;
            var items = PackageItem.getContents(parcel);
            for (int i = 0; i < items.getSlots(); i++) {
                ItemStack item = items.getStackInSlot(i);
                if (PackageItem.isPackage(item) || item.getItem() instanceof FluidStockItem) return false;
            }
        }
        return true;
    }

    @Override public List<BigItemStack> repack(int order, RandomSource random) {
        if(blocked.contains(order))throw new IllegalStateException("Blocked mixed order cannot be consumed");
        List<BigItemStack> result = prepared.get(order);
        if (result != null) return result;
        // Ordinary orders retain Create's exact recipe-aware packing implementation.
        var fragments = collectedPackages.get(order);
        if (fragments != null && fragments.stream().anyMatch(CompositePackageItem::isSealed))
            throw new IllegalStateException("Fluid order was not prepared before consumption");
        return super.repack(order, random);
    }

    private static final class FluidAmount {
        final FluidStack prototype;
        long remaining;
        FluidAmount(FluidStack fluid) { prototype = fluid.copyWithAmount(1); remaining = fluid.getAmount(); }
    }
    private static void addFluid(List<FluidAmount> totals, FluidStack fluid) {
        for (FluidAmount total : totals) if (FluidStack.isSameFluidSameComponents(total.prototype, fluid)) {
            total.remaining += fluid.getAmount(); return;
        }
        totals.add(new FluidAmount(fluid));
    }

    private List<BigItemStack> prepare(int order, List<ItemStack> fragments) {
        List<FluidAmount> fluidTotals = new ArrayList<>();
        PackageOrderWithCrafts context = null;
        for (ItemStack parcel : fragments) {
            var data = parcel.get(AllDataComponents.PACKAGE_ORDER_DATA);
            if (data.orderContext() != null && (!data.orderContext().isEmpty() || !data.orderContext().orderedCrafts().isEmpty())) context = data.orderContext();
            if (FluidPackageItem.isFluidPackage(parcel)) addFluid(fluidTotals, FluidPackageItem.contents(parcel));
            if (CompositePackageItem.isComposite(parcel)) for (FluidStack fluid : CompositePackageItem.fluids(parcel)) addFluid(fluidTotals, fluid);
        }
        if (context != null && context.orderedCrafts().stream().anyMatch(craft -> craft.pattern().stacks().stream()
            .anyMatch(entry -> entry.stack.getItem() instanceof FluidStockItem)))
            return prepareFluidRecipes(order, fragments, context, fluidTotals);
        // Let Create perform recipe grouping and item packing without replacing its rules.
        List<ItemStack> itemParcels = new ArrayList<>();
        for (BigItemStack entry : super.repack(order, owner == null ? RandomSource.create(0) : owner.getLevel().random)) {
            if (entry.count > 1_000 - itemParcels.size()) return fail("fragments");
            for (int i = 0; i < entry.count; i++) itemParcels.add(entry.stack.copyWithCount(1));
        }
        int itemIndex = 0, fluidIndex = 0;
        List<BigItemStack> result = new ArrayList<>();
        while (itemIndex < itemParcels.size() || fluidIndex < fluidTotals.size()) {
            // Native completeness checking supports fragment indices 0..999.
            if (result.size() == 1_000) return fail("fragments");
            ItemStack nativeParcel = itemIndex < itemParcels.size() ? itemParcels.get(itemIndex++) : ItemStack.EMPTY;
            var recipeData=nativeParcel.get(AllDataComponents.PACKAGE_ORDER_DATA);
            if(recipeData!=null&&recipeData.orderContext()!=null&&!recipeData.orderContext().orderedCrafts().isEmpty()) {
                // Fluids absent from this recipe are surplus, not ingredients of it.
                result.add(new BigItemStack(nativeParcel.copy(),1));
                continue;
            }
            ItemStackHandler slots = nativeParcel.isEmpty() ? new ItemStackHandler(PackageItem.SLOTS) : PackageItem.getContents(nativeParcel);
            List<FluidStack> fluids = new ArrayList<>();
            int space = CompositePackageItem.FLUID_CAPACITY;
            while (fluidIndex < fluidTotals.size() && space > 0 && fluids.size() < CompositePackageItem.MAX_FLUID_TYPES) {
                FluidAmount total = fluidTotals.get(fluidIndex);
                int amount = (int) Math.min(space, total.remaining);
                fluids.add(total.prototype.copyWithAmount(amount));
                total.remaining -= amount; space -= amount;
                if (total.remaining == 0) fluidIndex++;
            }
            ItemStack parcel = fluids.isEmpty() && !nativeParcel.isEmpty() ? nativeParcel.copy()
                : CompositePackageItem.containing(slots, fluids);
            if (!nativeParcel.isEmpty() && nativeParcel.has(AllDataComponents.PACKAGE_ORDER_DATA))
                parcel.set(AllDataComponents.PACKAGE_ORDER_DATA, nativeParcel.get(AllDataComponents.PACKAGE_ORDER_DATA));
            result.add(new BigItemStack(parcel, 1));
        }
        String address = PackageItem.getAddress(fragments.getFirst());
        for (int i = 0; i < result.size(); i++) {
            ItemStack parcel = result.get(i).stack;
            PackageItem.addAddress(parcel, address);
            boolean last = i == result.size() - 1;
            var nativeData = parcel.get(AllDataComponents.PACKAGE_ORDER_DATA);
            // Native recipe packages already own a new, complete order. Never turn
            // them back into fragments of the incoming order.
            if (nativeData == null)
                PackageItem.setOrder(parcel, order, 0, true, 0, true,
                    last && (context == null || context.orderedCrafts().isEmpty()) ? context : null);
        }
        return result;
    }

    private List<BigItemStack> prepareFluidRecipes(int order, List<ItemStack> fragments,
        PackageOrderWithCrafts context, List<FluidAmount> totals) {
        var stock = new InventorySummary();
        for (var box : fragments) {
            var items = PackageItem.getContents(box);
            for (int slot=0;slot<items.getSlots();slot++) stock.add(items.getStackInSlot(slot));
        }
        var result = new ArrayList<BigItemStack>();
        String address = PackageItem.getAddress(fragments.getFirst());
        var random = owner == null ? RandomSource.create(0) : owner.getLevel().random;
        for (var craft : context.orderedCrafts()) {
            int recipeOrder;
            do { recipeOrder = random.nextInt(); } while (recipeOrder == -1);
            for (int n=0;n<craft.count();n++) {
                if (result.size()>=1000) return fail("fragments");
                var slots = new ItemStackHandler(PackageItem.SLOTS);
                var fluids = new ArrayList<FluidStack>();
                int slot=0, volume=0;
                for (var entry : craft.pattern().stacks()) {
                    if (entry.stack.isEmpty()) continue;
                    var fluid = FluidStockItem.fluid(entry.stack);
                    if (fluid.isEmpty()) {
                        int amount = entry.count;
                        if (amount <= 0) return fail("invalid");
                        if (stock.getCountOf(entry.stack) < amount) return fail("ingredients");
                        stock.add(entry.stack, -amount);
                        while (amount > 0) {
                            if (slot >= slots.getSlots()) return fail("capacity");
                            int count = Math.min(amount, entry.stack.getMaxStackSize());
                            slots.setStackInSlot(slot++, entry.stack.copyWithCount(count));
                            amount -= count;
                        }
                    } else {
                        int amount=entry.count;
                        if (amount<=0) return fail("invalid");
                        if ((long)volume+amount>CompositePackageItem.FLUID_CAPACITY) return fail("capacity");
                        var total=totals.stream().filter(t -> FluidStack.isSameFluidSameComponents(t.prototype,fluid)).findFirst().orElse(null);
                        if (total==null || total.remaining<amount) return fail("ingredients");
                        total.remaining-=amount;volume+=amount;
                        var existing=fluids.stream().filter(f -> FluidStack.isSameFluidSameComponents(f,fluid)).findFirst();
                        if (existing.isPresent()) existing.get().grow(amount);
                        else fluids.add(fluid.copyWithAmount(amount));
                    }
                }
                if (fluids.size()>CompositePackageItem.MAX_FLUID_TYPES) return fail("capacity");
                var parcel=fluids.isEmpty()?PackageItem.containing(slots):CompositePackageItem.containing(slots,fluids);
                PackageItem.addAddress(parcel,address);
                PackageItem.setOrder(parcel,recipeOrder,0,true,0,true,
                    PackageOrderWithCrafts.singleRecipe(craft.pattern().stacks()));
                result.add(new BigItemStack(parcel,1));
            }
        }
        // Leftovers follow the native plain-material path, without recipe context.
        var leftovers = new ArrayList<ItemStack>();
        var slots = new ItemStackHandler(PackageItem.SLOTS);int slot=0;
        for (var entry : stock.getStacks()) {
            int remaining=entry.count;
            while (remaining>0) {
                int amount=Math.min(remaining,entry.stack.getMaxStackSize());
                slots.setStackInSlot(slot++,entry.stack.copyWithCount(amount));remaining-=amount;
                if (slot==slots.getSlots()) {leftovers.add(PackageItem.containing(slots));slots=new ItemStackHandler(PackageItem.SLOTS);slot=0;}
            }
        }
        if (slot>0) leftovers.add(PackageItem.containing(slots));
        for (var total : totals) while (total.remaining>0) {
            int amount=(int)Math.min(total.remaining,FluidPackageItem.CAPACITY);total.remaining-=amount;
            leftovers.add(FluidPackageItem.containingFluid(total.prototype.copyWithAmount(amount)));
            if (leftovers.size()+result.size()>1000) return fail("fragments");
        }
        if (!leftovers.isEmpty()) {
            for (int i=0;i<leftovers.size();i++) {
                PackageItem.addAddress(leftovers.get(i),address);
                PackageItem.setOrder(leftovers.get(i),order,0,true,i,i==leftovers.size()-1,null);
            }
            // Use a separate helper so the original collected fragments remain immutable.
            var helper=new CompositeRepackageHelper(null);
            for(var parcel:leftovers)helper.addPackageFragment(parcel);
            result.addAll(helper.repack(order,random));
        }
        return result.size()>1000?fail("fragments"):result;
    }
}
