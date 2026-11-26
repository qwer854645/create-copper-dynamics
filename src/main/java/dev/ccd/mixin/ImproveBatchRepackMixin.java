package dev.ccd.mixin;

import java.util.List;
import dev.ccd.compat.ImproveFluidCompat;
import dev.ccd.content.CompositePackageItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Pseudo
@Mixin(targets="com.molox.createimp.block.batch_repackager.BatchRepackagerBlockEntity",remap=false)
abstract class ImproveBatchRepackMixin {
    @WrapOperation(method="attemptToRepackage",at=@At(value="INVOKE",target="Lcom/molox/createimp/compat/fluidlogistics/FluidResourceRepackCompat;prepare(Ljava/util/List;ILnet/minecraft/util/RandomSource;Lcom/molox/createimp/block/batch_repackager/BatchPackageRepackageHelper;)Lcom/molox/createimp/compat/fluidlogistics/FluidResourceRepackCompat$Result;"),require=0)
    @Coerce
    private Object ccd$repack(List<ItemStack> fragments,int order,RandomSource random,@Coerce Object helper,
        Operation<Object> original,IItemHandler inventory) {
        if (fragments.stream().noneMatch(CompositePackageItem::isSealed)) {
            for(int slot=0;slot<inventory.getSlots();slot++) {
                var box=inventory.extractItem(slot,1,true);
                if(CompositePackageItem.isSealed(box)&&com.simibubi.create.content.logistics.box.PackageItem.getOrderId(box)==order)
                    return ImproveFluidCompat.repackResult(List.of());
            }
            return original.call(fragments,order,random,helper);
        }
        return ImproveFluidCompat.repackResult(ImproveFluidCompat.repack(fragments,order,random,helper,inventory));
    }
}
