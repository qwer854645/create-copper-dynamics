package dev.ccd.mixin;

import com.simibubi.create.content.processing.basin.BasinMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.neoforged.neoforge.items.ItemStackHandler;

@Mixin(BasinMovementBehaviour.class)
abstract class FluidBasinMovementInventoryMixin {
    @Inject(method="getOrReadInventory",at=@At("HEAD"),cancellable=true)
    private void ccd$slots(MovementContext context,CallbackInfoReturnable<java.util.Map<String,ItemStackHandler>> cir){
        if(!(context.state.getBlock() instanceof dev.ccd.content.FluidBasinBlock))return;
        var result=new java.util.HashMap<String,ItemStackHandler>();
        for(var key:java.util.List.of("InputItems","OutputItems")){
            var inventory=new ItemStackHandler(dev.ccd.content.FluidBasinBlockEntity.ITEM_SLOTS);
            var saved=context.blockEntityData.getCompound(key).copy();
            saved.putInt("Size",dev.ccd.content.FluidBasinBlockEntity.ITEM_SLOTS);
            inventory.deserializeNBT(context.world.registryAccess(),saved);result.put(key,inventory);
        }
        cir.setReturnValue(result);
    }
}
