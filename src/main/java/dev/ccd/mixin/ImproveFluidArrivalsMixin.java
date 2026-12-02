package dev.ccd.mixin;

import java.util.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import dev.ccd.content.FluidPackagerBlockEntity;
import dev.ccd.content.FluidGaugeBlockEntity;
import dev.ccd.logistics.FluidArrivalTracker;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Improve queries several entrances; each physical arrival may settle a queue only once. */
@Mixin(FluidPackagerBlockEntity.class)
abstract class ImproveFluidArrivalsMixin {
    @Unique private Map<FluidArrivalTracker.Source,FluidArrivalTracker.View> ccd$previousSources=Map.of();
    @WrapMethod(method="getAvailableItems")
    private InventorySummary ccd$observeSources(Operation<InventorySummary> original) {
        var packager=(FluidPackagerBlockEntity)(Object)this;
        var level=packager.getLevel();
        if(!net.neoforged.fml.ModList.get().isLoaded("createimp") || level==null || level.isClientSide()
            || dev.ccd.logistics.FluidStockScope.active() || !dev.ccd.CCDFeatures.enabled(packager.getBlockState())
            || !dev.ccd.CCDFeatures.enabled("fluid_package"))return original.call();
        var sources=dev.ccd.logistics.FluidAccess.resolve(level,packager.targetFluidPos(),
            packager.getBlockState().getValue(com.simibubi.create.content.logistics.packager.PackagerBlock.FACING));
        var current=FluidArrivalTracker.snapshot(level,sources);
        var result=original.call();
        var previous=ccd$previousSources;
        ccd$previousSources=current;
        var queues=Collections.newSetFromMap(new IdentityHashMap<RequestPromiseQueue,Boolean>());
        for(var side:Direction.values()) {
            var pos=packager.getBlockPos().relative(side);
            if(!level.hasChunkAt(pos))continue;
            var be=level.getBlockEntity(pos);
            if(be instanceof FluidGaugeBlockEntity gauge && gauge.getRestockedPackager()==packager)
                for(var panel:gauge.panels.values())if(panel.isActive())queues.add(panel.restockerPromises);
            if(be instanceof PackagerLinkBlockEntity link && link.getPackager()==packager) {
                var queue=Create.LOGISTICS.getQueuedPromises(link.behaviour.freqId);if(queue!=null)queues.add(queue);
            }
        }
        for(var queue:queues)FluidArrivalTracker.observe(queue,previous,current);
        return result;
    }
    @WrapMethod(method="notifyFluidArrivals")
    private void ccd$physicalArrivals(InventorySummary before,InventorySummary after,Operation<Void> original) {
        if(!net.neoforged.fml.ModList.get().isLoaded("createimp"))original.call(before,after);
    }
}
