package dev.ccd.mixin.ccb;

import dev.ccd.compat.CCBPackageCompat;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replace only the optional fluid bridge, never CCB's gas processing implementation. */
@Pseudo
@Mixin(targets="net.ty.createcraftedbeginning.compat.fluidlogistics.FluidPackageCargo",remap=false)
abstract class CCBFluidPackageCargoMixin {
    @Inject(method="isFluidComponent",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$component(DataComponentType<?> type,CallbackInfoReturnable<Boolean> cir){if(CCBPackageCompat.active())cir.setReturnValue(CCBPackageCompat.fluidComponent(type));}
    @Inject(method="hasFluid",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$has(ItemStack box,CallbackInfoReturnable<Boolean> cir){if(CCBPackageCompat.active())cir.setReturnValue(!CCBPackageCompat.fluids(box).isEmpty());}
    @Inject(method="removeFluid",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$remove(ItemStack box,CallbackInfo ci){if(CCBPackageCompat.active()){CCBPackageCompat.removeFluid(box);ci.cancel();}}
    @Inject(method="fluidOnly",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$only(ItemStack box,CallbackInfoReturnable<ItemStack> cir){if(CCBPackageCompat.active())cir.setReturnValue(CCBPackageCompat.fluidOnly(box));}
    @Inject(method="transfer",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$transfer(ItemStack box,IFluidHandler target,IFluidHandler.FluidAction action,CallbackInfoReturnable<Boolean> cir){if(CCBPackageCompat.active())cir.setReturnValue(CCBPackageCompat.transfer(box,target,action));}
}
