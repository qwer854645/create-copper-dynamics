package dev.ccd.compat;

import dev.ccd.CCDFeatures;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidSourceVaultBlock;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Sneaking normally skips block use; handle vault ports before BucketItem places fluid. */
@EventBusSubscriber(modid=CopperDynamics.ID)
public final class VaultContainerInteraction {
    private VaultContainerInteraction() {}
    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock event){
        var level=event.getLevel();var pos=event.getPos();var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof FluidSourceVaultBlock)||!event.getEntity().isShiftKeyDown())return;
        var stack=event.getItemStack();
        if(stack.is(net.neoforged.neoforge.common.Tags.Items.TOOLS_WRENCH)
            ||stack.copyWithCount(1).getCapability(Capabilities.FluidHandler.ITEM)==null)return;
        // Respect cancellations, feature switches and the same interaction permissions as buckets.
        var player=event.getEntity();
        boolean allowed=!player.isSpectator()&&CCDFeatures.enabled(state)&&CCDFeatures.enabled(stack.getItem())
            &&level.mayInteract(player,pos)&&player.mayUseItemAt(pos,event.getFace(),stack);
        event.setCanceled(true);
        event.setCancellationResult(allowed?InteractionResult.SUCCESS:InteractionResult.FAIL);
        if(allowed)state.useItemOn(stack,level,player,event.getHand(),event.getHitVec());
    }
}
