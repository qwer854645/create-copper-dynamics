package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.processing.burner.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlazeBurnerRenderer.class)
abstract class TankBurnerKeeperVisualMixin {
    @WrapOperation(method="renderSafe(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",at=@At(value="INVOKE",target="Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;getHeatLevelFromBlock()Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlock$HeatLevel;"))
    private BlazeBurnerBlock.HeatLevel ccd$keeperPose(BlazeBurnerBlockEntity burner,Operation<BlazeBurnerBlock.HeatLevel> original){
        return burner instanceof dev.ccd.content.TankBlazeBurnerBlockEntity?burner.getHeatLevelForRender():original.call(burner);
    }
}
