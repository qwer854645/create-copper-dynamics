package dev.ccd.mixin;

import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native confirmation still owns validation, addressing and packet dispatch. */
@Mixin(StockKeeperRequestScreen.class)
abstract class FluidRequestContextMixin {
    @org.spongepowered.asm.mixin.injection.ModifyArg(method="sendIt",at=@At(value="INVOKE",target="Lcom/simibubi/create/content/logistics/stockTicker/PackageOrderRequestPacket;<init>(Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/content/logistics/stockTicker/PackageOrderWithCrafts;Ljava/lang/String;Z)V"),index=1)
    private PackageOrderWithCrafts ccd$fluidCraftContext(PackageOrderWithCrafts original) {
        return dev.ccd.client.FluidRequestScreen.context((StockKeeperRequestScreen)(Object)this,original);
    }
}
