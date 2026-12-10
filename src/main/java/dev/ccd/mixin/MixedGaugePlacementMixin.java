package dev.ccd.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import dev.ccd.logistics.MixedGaugePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FactoryPanelBlock.class)
abstract class MixedGaugePlacementMixin {
    @Inject(method="useItemOn",at=@At("HEAD"),cancellable=true)
    private void ccd$append(ItemStack held,BlockState state,Level level,BlockPos pos,Player player,
        InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!held.is(dev.ccd.CopperDynamics.FLUID_GAUGE_ITEM.get())) return;
        var result=MixedGaugePlacement.use(held,level,pos,player,hand,hit);
        if(result!=null)cir.setReturnValue(result);
    }
}
