package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import dev.ccd.compat.CCBPackageCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.util.RandomSource;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.world.item.ItemStack;

/** Keep CCB's gas planner; its gas-free item fragments use CCD's fluid-aware helper. */
@Pseudo
@Mixin(targets="net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs",remap=false)
abstract class CCBGasRepackagerSafetyMixin {
    @WrapOperation(method={"createMixedOrderOutput","createNonGasOrderOutput"},at=@At(value="NEW",target="com/simibubi/create/content/logistics/packager/repackager/PackageRepackageHelper"),require=0)
    private static PackageRepackageHelper ccd$fluidAware(Operation<PackageRepackageHelper> original){
        return CCBPackageCompat.active()?new dev.ccd.logistics.CCBFluidRepackageHelper():original.call();
    }
    @Inject(method="createMixedOrderOutput",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$recipeContext(int order,List<?> candidates,long pressure,RandomSource random,CallbackInfoReturnable<Object> cir){
        if(!CCBPackageCompat.active())return;
        try{
            var boxes=new ArrayList<ItemStack>();
            for(var candidate:candidates)boxes.add((ItemStack)candidate.getClass().getMethod("box").invoke(candidate));
            if(boxes.stream().noneMatch(CCBPackageCompat::hasFluidComponent))return;
            var result=Class.forName("net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs$OutputResult");
            if(!CCBPackageCompat.validRepackInputs(order,boxes))
                cir.setReturnValue(result.getConstructor(List.class,boolean.class).newInstance(List.of(),false));
            else if(boxes.stream().anyMatch(CCBPackageCompat::hasCrafts))
                cir.setReturnValue(result.getConstructor(List.class,boolean.class).newInstance(CCBPackageCompat.preserveRecipeOrder(boxes),false));
        }catch(ReflectiveOperationException error){throw new IllegalStateException("CCB mixed recipe context contract changed",error);}
    }
}
