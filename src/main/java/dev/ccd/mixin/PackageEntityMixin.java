package dev.ccd.mixin;

import com.simibubi.create.content.logistics.box.PackageEntity;
import dev.ccd.content.FluidPackageItem;
import dev.ccd.content.CompositePackageItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PackageEntity.class)
abstract class PackageEntityMixin {
    @Shadow public ItemStack box;

    @Inject(method = "onInsideBlock", at = @At("HEAD"), cancellable = true)
    private void ccd$sealedParcelResistsWater(BlockState state, CallbackInfo ci) {
        if (CompositePackageItem.isSealed(box) && (state.is(Blocks.WATER)
            || (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)))) {
            ci.cancel();
        }
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void ccd$spillMetalParcel(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (!CompositePackageItem.isSealed(box)) return;
        PackageEntity entity = (PackageEntity) (Object) this;
        var fluids = CompositePackageItem.isComposite(box) ? CompositePackageItem.fluids(box)
            : java.util.List.of(FluidPackageItem.contents(box));
        for (var fluid : fluids) {
            if (fluid.getAmount() < net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME) continue;
            var sample = fluid.copyWithAmount(net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME);
            var tank = new net.neoforged.neoforge.fluids.capability.templates.FluidTank(sample.getAmount());
            tank.setFluid(sample);
            if (net.neoforged.neoforge.fluids.FluidUtil.tryPlaceFluid(null, level,
                net.minecraft.world.InteractionHand.MAIN_HAND, entity.blockPosition(), tank, sample)) break;
        }
        // Brass contents use Create's ordinary package opening, including spawn eggs.
        // Copper has no physical item payload and must never create a recovery parcel.
        if (CompositePackageItem.isComposite(box)) return;
        box = ItemStack.EMPTY;
        ci.cancel();
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
    private void ccd$discardOpenedShell(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (CompositePackageItem.isSealed(box)) box = ItemStack.EMPTY;
    }
}
