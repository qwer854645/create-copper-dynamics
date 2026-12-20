package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import dev.ccd.content.SmartItemDrainBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemDrainBlockEntity.class)
abstract class SmartDrainTankRoutingMixin {
    @WrapOperation(method="continueProcessing",at=@At(value="INVOKE",target="Lcom/simibubi/create/foundation/blockEntity/behaviour/fluid/SmartFluidTankBehaviour;getPrimaryHandler()Lcom/simibubi/create/foundation/fluid/SmartFluidTank;"))
    private SmartFluidTank ccd$route(SmartFluidTankBehaviour storage,Operation<SmartFluidTank> original){
        return (Object)this instanceof SmartItemDrainBlockEntity drain?drain.processingTank():original.call(storage);
    }
}
