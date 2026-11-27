package dev.ccd.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRenderer;
import dev.ccd.content.FluidBasinBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(BasinRenderer.class)
abstract class FluidBasinRendererMixin {
    // Preserve native fluid partitioning and animation; only normalize height to CCD's input capacity.
    @ModifyConstant(method="renderFluids", constant=@Constant(floatValue=2000))
    private float ccd$workingCapacity(float original, BasinBlockEntity basin, float partialTicks,
        PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        return basin instanceof FluidBasinBlockEntity ? FluidBasinBlockEntity.WORKING_CAPACITY : original;
    }
}
