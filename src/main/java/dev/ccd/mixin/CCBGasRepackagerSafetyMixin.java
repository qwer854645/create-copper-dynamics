package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import dev.ccd.compat.CCBPackageCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Keep CCB's gas planner; its gas-free item fragments use CCD's fluid-aware helper. */
@Pseudo
@Mixin(targets="net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs",remap=false)
abstract class CCBGasRepackagerSafetyMixin {
    @WrapOperation(method="createMixedOrderOutput",at=@At(value="NEW",target="com/simibubi/create/content/logistics/packager/repackager/PackageRepackageHelper"),require=0)
    private static PackageRepackageHelper ccd$fluidAware(Operation<PackageRepackageHelper> original){
        return CCBPackageCompat.active()?new dev.ccd.logistics.CCBFluidRepackageHelper():original.call();
    }
}
