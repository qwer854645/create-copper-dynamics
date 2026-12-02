package dev.ccd.mixin;

import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import dev.ccd.logistics.FluidArrivalTracker;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Persist the shared baseline with its owning native queue, independent of packager load order. */
@Mixin(RequestPromiseQueue.class)
abstract class FluidArrivalQueueMixin implements FluidArrivalTracker.QueueState {
    @Shadow private Runnable onChanged;
    @Override public void ccd$arrivalsChanged() { onChanged.run(); }
    @Inject(method="write",at=@At("RETURN"))
    private void ccd$savePhysicalStock(HolderLookup.Provider registries,CallbackInfoReturnable<CompoundTag> cir) {
        var saved=FluidArrivalTracker.saveQueue((RequestPromiseQueue)(Object)this,registries);
        if(!saved.isEmpty())cir.getReturnValue().put("CCDPhysicalStock",saved);
    }
    @Inject(method="read",at=@At("RETURN"))
    private static void ccd$loadPhysicalStock(CompoundTag tag,HolderLookup.Provider registries,Runnable onChanged,
        CallbackInfoReturnable<RequestPromiseQueue> cir) {
        if(tag.contains("CCDPhysicalStock"))FluidArrivalTracker.loadQueue(cir.getReturnValue(),
            tag.getList("CCDPhysicalStock",Tag.TAG_COMPOUND),registries);
    }
}
