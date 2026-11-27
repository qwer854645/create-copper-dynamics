package dev.ccd.mixin;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.ccd.content.FluidBasinBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Change only native constructor arguments for CCD; private callbacks and inventory/tank couples stay native. */
@Mixin(BasinBlockEntity.class)
abstract class FluidBasinStorageMixin {
    @ModifyArg(method="<init>", at=@At(value="INVOKE", target=
        "Lcom/simibubi/create/content/processing/basin/BasinInventory;<init>(ILcom/simibubi/create/content/processing/basin/BasinBlockEntity;)V"), index=0)
    private int ccd$itemSlots(int original) {
        return (Object)this instanceof FluidBasinBlockEntity ? FluidBasinBlockEntity.ITEM_SLOTS : original;
    }
    @ModifyArgs(method="addBehaviours", at=@At(value="INVOKE", target=
        "Lcom/simibubi/create/foundation/blockEntity/behaviour/fluid/SmartFluidTankBehaviour;<init>(Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;Lcom/simibubi/create/foundation/blockEntity/SmartBlockEntity;IIZ)V"))
    private void ccd$fluidSlots(Args args) {
        if (!((Object)this instanceof FluidBasinBlockEntity)) return;
        args.set(2, FluidBasinBlockEntity.FLUID_SLOTS);
        args.set(3, FluidBasinBlockEntity.SLOT_CAPACITY);
    }
    @ModifyConstant(method="createFluidParticles", constant=@Constant(floatValue=2000))
    private float ccd$particleLevel(float original) {
        return (Object)this instanceof FluidBasinBlockEntity ? FluidBasinBlockEntity.WORKING_CAPACITY : original;
    }
}
