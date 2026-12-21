package dev.ccd.mixin;

import dev.ccd.compat.CCBPackageCompat;
import java.util.List;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CCB's native item repacker does not yet aggregate CCD fluid components. */
@Pseudo
@Mixin(targets="net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs",remap=false)
abstract class CCBGasRepackagerSafetyMixin {
    @Inject(method="createMixedOrderOutput",at=@At("HEAD"),cancellable=true,require=0)
    private static void ccd$preserveFluid(int order,List<?> candidates,long limit,RandomSource random,
        CallbackInfoReturnable<Object> cir){
        if(!CCBPackageCompat.active())return;
        try{
            for(var candidate:candidates){
                var box=(net.minecraft.world.item.ItemStack)candidate.getClass().getMethod("box").invoke(candidate);
                if(!CCBPackageCompat.fluids(box).isEmpty()){
                    var result=Class.forName("net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs$OutputResult");
                    cir.setReturnValue(result.getField("EMPTY").get(null));return;
                }
            }
        }catch(ReflectiveOperationException error){throw new IllegalStateException("CCB mixed cargo safety contract changed",error);}
    }
}
