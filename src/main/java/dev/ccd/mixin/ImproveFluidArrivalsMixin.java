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
import dev.ccd.logistics.FluidInventoryBehaviour;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;

/** Snapshot per actual promise queue and fluid source, including decreases and initial observations. */
@Mixin(FluidPackagerBlockEntity.class)
abstract class ImproveFluidArrivalsMixin {
    private static final Map<RequestPromiseQueue,Map<Object,InventorySummary>> CCD_ARRIVALS=new WeakHashMap<>();
    private record Source(Object level,Set<net.minecraft.core.BlockPos> positions) {}
    @WrapMethod(method="notifyFluidArrivals")
    private void ccd$oncePerSource(InventorySummary before,InventorySummary after,Operation<Void> original) {
        if(!net.neoforged.fml.ModList.get().isLoaded("createimp")){original.call(before,after);return;}
        var packager=(FluidPackagerBlockEntity)(Object)this;
        var inventory=packager.targetInventory.getIdentifiedInventory();
        if(inventory==null || !(inventory.identifier() instanceof FluidInventoryBehaviour.AccessId id)) {original.call(before,after);return;}
        var source=new Source(packager.getLevel(),id.sources());
        var queues=Collections.newSetFromMap(new IdentityHashMap<RequestPromiseQueue,Boolean>());
        for(var side:Direction.values()) {
            var pos=packager.getBlockPos().relative(side);
            if(!packager.getLevel().hasChunkAt(pos))continue;
            var be=packager.getLevel().getBlockEntity(pos);
            if(be instanceof FluidGaugeBlockEntity gauge && gauge.getRestockedPackager()==packager)
                for(var panel:gauge.panels.values())if(panel.isActive())queues.add(panel.restockerPromises);
            if(be instanceof PackagerLinkBlockEntity link && link.getPackager()==packager) {
                var queue=Create.LOGISTICS.getQueuedPromises(link.behaviour.freqId);if(queue!=null)queues.add(queue);
            }
        }
        for(var queue:queues) {
            var snapshots=CCD_ARRIVALS.computeIfAbsent(queue,ignored->new HashMap<>());
            var previous=snapshots.put(source,after.copy());
            if(previous==null)previous=before;
            for(var entry:after.getStacks()) {
                int added=entry.count-previous.getCountOf(entry.stack);
                if(added>0)queue.itemEnteredSystem(entry.stack,added);
            }
        }
    }
}
