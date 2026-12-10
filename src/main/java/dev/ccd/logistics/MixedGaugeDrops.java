package dev.ccd.logistics;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import dev.ccd.CopperDynamics;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

@EventBusSubscriber(modid=CopperDynamics.ID)
public final class MixedGaugeDrops {
    @SubscribeEvent
    public static void drops(BlockDropsEvent event) {
        if(!(event.getBlockEntity() instanceof FactoryPanelBlockEntity host)||!MixedGaugeHost.hasTypes(host))return;
        var stacks=new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
        for(var panel:host.panels.values())if(panel.isActive()) {
            var stack=MixedGaugeHost.item(panel);
            if(stack.isEmpty())return;
            stacks.add(stack);
        }
        event.getDrops().clear();
        for(var stack:stacks)event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(
            event.getLevel(),event.getPos().getX()+.5,event.getPos().getY()+.5,event.getPos().getZ()+.5,stack));
    }
}
