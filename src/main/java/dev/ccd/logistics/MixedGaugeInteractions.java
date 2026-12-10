package dev.ccd.logistics;

import dev.ccd.CopperDynamics;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Run before panel frameworks consume the block click or redirect item placement. */
@EventBusSubscriber(modid = CopperDynamics.ID)
public final class MixedGaugeInteractions {
    private MixedGaugeInteractions() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        var held = event.getItemStack();
        if (!MixedGaugeHost.isPanelItem(held)) return;
        var level = event.getLevel();
        var pos = event.getPos();
        if (!(level.getBlockEntity(pos) instanceof
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity)) {
            // Empty quadrants have no hit shape. The player's ray hits the backing
            // block, while the panel host occupies the adjacent placement cell.
            if (event.getFace() == null) return;
            pos = pos.relative(event.getFace());
        }
        if (!(level.getBlockEntity(pos) instanceof
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity host)) return;
        if (!pos.equals(event.getPos()) &&
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.connectedDirection(host.getBlockState()) != event.getFace()) return;
        // Only own interactions involving CCD. Foreign-only hosts keep their framework's path.
        if (!held.is(CopperDynamics.FLUID_GAUGE_ITEM.get()) && !MixedGaugeHost.hasTypes(host)) return;
        var result = MixedGaugePlacement.use(held, level, pos, event.getEntity(),
            event.getHand(), event.getHitVec());
        if (result == null) return;
        event.setCanceled(true);
        event.setCancellationResult(result == ItemInteractionResult.FAIL ? InteractionResult.FAIL
            : InteractionResult.sidedSuccess(level.isClientSide()));
    }
}
