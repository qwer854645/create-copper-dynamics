package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Sneaking normally bypasses block use; vault containers always use the same exchange path. */
@EventBusSubscriber(modid=CopperDynamics.ID)
public final class VaultContainerInteraction {
    private VaultContainerInteraction() {}
    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock event){
        var state=event.getLevel().getBlockState(event.getPos());
        if(!(state.getBlock() instanceof FluidSourceVaultBlock))return;
        var stack=event.getItemStack();
        if(stack.is(net.neoforged.neoforge.common.Tags.Items.TOOLS_WRENCH)
            ||stack.copyWithCount(1).getCapability(Capabilities.FluidHandler.ITEM)==null)return;
        var player=event.getEntity();
        if(player.isSpectator()||!dev.ccd.CCDFeatures.enabled(state)
            ||!event.getLevel().mayInteract(player,event.getPos())
            ||!player.mayUseItemAt(event.getPos(),event.getFace(),stack))return;
        var result=state.useItemOn(stack,event.getLevel(),player,event.getHand(),event.getHitVec());
        if(result.consumesAction()){
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
