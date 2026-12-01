package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extend only the native keeper check, retaining its scan and seat handling. */
@Mixin(StockTickerBlockEntity.class)
abstract class TankBurnerStockKeeperMixin {
    @WrapOperation(method="isKeeperPresent",at=@At(value="INVOKE",target="Lcom/tterrag/registrate/util/entry/BlockEntityEntry;is(Lnet/minecraft/world/level/block/entity/BlockEntity;)Z"))
    private boolean ccd$tankKeeper(BlockEntityEntry<?> entry,BlockEntity entity,Operation<Boolean> original){
        return original.call(entry,entity)||entity instanceof dev.ccd.content.TankBlazeBurnerBlockEntity
            &&dev.ccd.CCDFeatures.enabled(entity.getBlockState());
    }
}
