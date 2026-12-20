package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import dev.ccd.content.SmartItemDrainBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Adjust only the displayed filter item, never the native outline or interaction transform. */
@Mixin(FilteringRenderer.class)
abstract class SmartDrainFilterItemDepthMixin {
    @WrapOperation(method="renderOnBlockEntity",at=@At(value="INVOKE",target="Lcom/simibubi/create/foundation/blockEntity/behaviour/ValueBoxRenderer;renderItemIntoValueBox(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"))
    private static void ccd$flush(ItemStack item,PoseStack pose,MultiBufferSource buffers,int light,int overlay,
        Operation<Void> original,@Local(argsOnly=true) SmartBlockEntity entity){
        if(!(entity instanceof SmartItemDrainBlockEntity)){original.call(item,pose,buffers,light,overlay);return;}
        pose.pushPose();
        pose.translate(0,0,1/12d);
        original.call(item,pose,buffers,light,overlay);
        pose.popPose();
    }
}
