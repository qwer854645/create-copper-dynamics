package dev.ccd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import dev.ccd.content.FluidArmBlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hide only CCD's internal cargo from item rendering; the real held state remains intact. */
@Mixin(ArmRenderer.class)
abstract class PipetteHeldItemRenderMixin {
    @ModifyExpressionValue(method="renderSafe(Lcom/simibubi/create/content/kinetics/mechanicalArm/ArmBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at=@At(value="FIELD",target="Lcom/simibubi/create/content/kinetics/mechanicalArm/ArmBlockEntity;heldItem:Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ccd$liquidIsNotAnItem(ItemStack original,@Local(argsOnly=true) ArmBlockEntity arm) {
        return arm instanceof FluidArmBlockEntity ? ItemStack.EMPTY : original;
    }
}
