package dev.ccd.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import dev.ccd.logistics.MixedGaugeHost;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FactoryPanelBlockEntity.class)
abstract class MixedGaugePersistenceMixin {
    @Inject(method="getRestockedPackager",at=@At("HEAD"),cancellable=true)
    private void ccd$fluidPackager(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<com.simibubi.create.content.logistics.packager.PackagerBlockEntity> cir) {
        var host=(FactoryPanelBlockEntity)(Object)this;
        if(!MixedGaugeHost.managed(host)||host.getLevel()==null)return;
        var rear=host.getBlockPos().relative(com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.connectedDirection(host.getBlockState()).getOpposite());
        if(host.getLevel().getBlockEntity(rear) instanceof dev.ccd.content.FluidPackagerBlockEntity packager)cir.setReturnValue(packager);
    }
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="destroy",at=@At(value="INVOKE",target="Lcom/simibubi/create/content/logistics/factoryBoard/FactoryPanelBlockEntity;activePanels()I"))
    private int ccd$noDuplicateLoot(FactoryPanelBlockEntity host,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Integer> original) {
        return MixedGaugeHost.managed(host)?1:original.call(host);
    }
    @Inject(method="read", at=@At("HEAD"))
    private void ccd$restoreTypes(CompoundTag tag, HolderLookup.Provider registries, boolean packet, CallbackInfo ci) {
        MixedGaugeHost.restore((FactoryPanelBlockEntity)(Object)this,tag);
    }
    @Inject(method="write", at=@At("RETURN"))
    private void ccd$saveTypes(CompoundTag tag, HolderLookup.Provider registries, boolean packet, CallbackInfo ci) {
        MixedGaugeHost.save((FactoryPanelBlockEntity)(Object)this,tag);
    }
}
