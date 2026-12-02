package dev.ccd.mixin;

import dev.ccd.compat.ImproveFluidCompat;
import dev.ccd.content.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.molox.createimp.compat.fluidlogistics.TemplateFluidDisplayHelper",remap=false)
abstract class ImproveFluidDisplayMixin {
    @Inject(method={"formatStorageAmount","formatPreciseAmount"},at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$format(int amount,CallbackInfoReturnable<String> cir) {
        if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(amount+" mB");
    }
    @Inject(method="adjustFluidAmount",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$adjust(int current,boolean add,boolean shift,boolean control,int minimum,int maximum,CallbackInfoReturnable<Integer> cir) {
        if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(dev.ccd.compat.CourierAmounts.adjust(current,add,shift,control,minimum,maximum,1));
    }
    @Inject(method="stockKeeperFluidStep",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$step(boolean shift,boolean control,CallbackInfoReturnable<Integer> cir) {
        if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(control?1:shift?100:1000);
    }
    @Inject(method="isVirtualFluidDisplay",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$virtual(ItemStack stack,CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof FluidStockItem) cir.setReturnValue(true);
        else if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(false);
    }
    @Inject(method="getFluid",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$fluid(ItemStack stack,CallbackInfoReturnable<FluidStack> cir) {
        if (stack.getItem() instanceof FluidStockItem || !ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(FluidStockItem.fluid(stack).copy());
    }
    @Inject(method="createVirtualFluidGhostStack",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$token(FluidStack fluid,CallbackInfoReturnable<ItemStack> cir) {
        cir.setReturnValue(FluidStockItem.of(fluid));
    }
    @Inject(method="normalizeFluidDisplay",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$normalize(ItemStack stack,CallbackInfoReturnable<ItemStack> cir) {
        if (stack.getItem() instanceof FluidStockItem) cir.setReturnValue(FluidStockItem.of(FluidStockItem.fluid(stack)));
    }
    @Inject(method="maxFluidAmount",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$maximum(ItemStack stack,CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof FluidStockItem || !ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(100_000);
    }
    @Inject(method="isFluidPackageItemType",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$packageType(ItemStack stack,CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof FluidPackageItem) cir.setReturnValue(true);
        else if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(false);
    }
    @Inject(method="findContainedFluidsInPackage",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$contents(ItemStack stack,CallbackInfoReturnable<java.util.List<FluidStack>> cir) {
        if (CompositePackageItem.isSealed(stack) || !ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(ImproveFluidCompat.fluids(stack));
    }
    @Inject(method="findRealFluidInPackage",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$single(ItemStack stack,CallbackInfoReturnable<FluidStack> cir) {
        if (CompositePackageItem.isSealed(stack) || !ImproveFluidCompat.fluidLogisticsLoaded()) {
            var fluids=ImproveFluidCompat.fluids(stack);
            cir.setReturnValue(fluids.size()==1?fluids.getFirst():FluidStack.EMPTY);
        }
    }
    @Inject(method="isPureFluidPackage",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$pure(ItemStack stack,CallbackInfoReturnable<Boolean> cir) {
        if (CompositePackageItem.isSealed(stack) || !ImproveFluidCompat.fluidLogisticsLoaded()) {
            var items=com.simibubi.create.content.logistics.box.PackageItem.getContents(stack);
            boolean empty=true;for(int slot=0;slot<items.getSlots();slot++)empty&=items.getStackInSlot(slot).isEmpty();
            cir.setReturnValue(empty&&ImproveFluidCompat.fluids(stack).size()==1);
        }
    }
    @Inject(method={"createRealFluidTankStack","createFluidPackageBox"},at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$physical(FluidStack fluid,CallbackInfoReturnable<ItemStack> cir) {
        if (!ImproveFluidCompat.fluidLogisticsLoaded())
            cir.setReturnValue(fluid.isEmpty()?ItemStack.EMPTY:FluidPackageItem.containingFluid(fluid));
    }
    @Inject(method="tankCapacity",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$capacity(CallbackInfoReturnable<Integer> cir) {
        if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(FluidPackageItem.CAPACITY);
    }
    @Inject(method="isFluidPackager",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$packager(com.simibubi.create.content.logistics.packager.PackagerBlockEntity packager,CallbackInfoReturnable<Boolean> cir) {
        if (packager instanceof FluidPackagerBlockEntity) cir.setReturnValue(true);
        else if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(false);
    }
    @Inject(method="identifyFluidPackagerTarget",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$target(com.simibubi.create.content.logistics.packager.PackagerBlockEntity packager,CallbackInfoReturnable<com.simibubi.create.api.packager.InventoryIdentifier> cir) {
        if (packager instanceof FluidPackagerBlockEntity) {
            var inventory=packager.targetInventory.getIdentifiedInventory();cir.setReturnValue(inventory==null?null:inventory.identifier());
        } else if (!ImproveFluidCompat.fluidLogisticsLoaded()) cir.setReturnValue(null);
    }
}
