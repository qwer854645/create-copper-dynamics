package dev.ccd.logistics;

import com.simibubi.create.content.logistics.factoryBoard.*;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class MixedGaugePlacement {
    private MixedGaugePlacement() {}
    public static ItemInteractionResult use(ItemStack held, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        var type = MixedGaugeHost.type(held);
        if (!(level.getBlockEntity(pos) instanceof FactoryPanelBlockEntity host)) return null;
        var slot = FactoryPanelBlock.getTargetedSlot(pos,host.getBlockState(),hit.getLocation());
        if(type==null){
            if(!MixedGaugeHost.isPanelItem(held))return null;
            if(host.panels.get(slot).isActive())return ItemInteractionResult.SUCCESS;
            if(level.isClientSide())return ItemInteractionResult.SUCCESS;
            try {
                var id=held.getItem().getClass().getMethod("gaugeTypeId").invoke(held.getItem());
                var hooks=Class.forName("com.yision.fluidlogistics.content.logistics.factoryGauge.FactoryGaugeHostHooks");
                var network=LogisticallyLinkedBlockItem.networkFromStack(held);
                if(network==null)return ItemInteractionResult.FAIL;
                if(!com.simibubi.create.Create.LOGISTICS.mayInteract(network,player))return ItemInteractionResult.FAIL;
                var add=hooks.getMethod("addPanelOfType",FactoryPanelBlockEntity.class,FactoryPanelBlock.PanelSlot.class,java.util.UUID.class,net.minecraft.resources.ResourceLocation.class);
                if((Boolean)add.invoke(null,host,slot,network,id)) {
                    host.notifyUpdate();if(!player.isCreative())held.shrink(1);
                    return ItemInteractionResult.SUCCESS;
                }
            } catch(NoSuchMethodException|ClassNotFoundException ignored) {
                // Try the independent Deployer placement contract below.
            } catch(ReflectiveOperationException error){throw new IllegalStateException("Registered gauge placement failed",error);}
            try {
                var ready=held.getItem().getClass().getMethod("isReadyForPlacement",ItemStack.class,Level.class,BlockPos.class,Player.class)
                    .invoke(held.getItem(),held,level,pos,player);
                if(ready!=null)return ItemInteractionResult.FAIL;
                var method=held.getItem().getClass().getMethod("applyToSlot",FactoryPanelBlockEntity.class,FactoryPanelBlock.PanelSlot.class,java.util.UUID.class);
                var network=LogisticallyLinkedBlockItem.networkFromStack(held);
                if((Boolean)method.invoke(held.getItem(),host,slot,network)){
                    var context=new net.minecraft.world.item.context.BlockPlaceContext(player,hand,held,hit);
                    held.getItem().getClass().getMethod("applyExtraPlacementData",net.minecraft.world.item.context.BlockPlaceContext.class,
                        FactoryPanelBlockEntity.class,FactoryPanelBlock.PanelSlot.class).invoke(held.getItem(),context,host,slot);
                    return ItemInteractionResult.SUCCESS;
                }
            } catch(NoSuchMethodException ignored) {
                return null;
            } catch(ReflectiveOperationException error){throw new IllegalStateException("Gauge placement API failed",error);}
            return null;
        }
        if (host.panels.get(slot).isActive()) return ItemInteractionResult.SUCCESS;
        var fixed = FactoryPanelBlockItem.fixCtrlCopiedStack(held);
        var network = LogisticallyLinkedBlockItem.networkFromStack(fixed);
        if (network == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!com.simibubi.create.Create.LOGISTICS.mayInteract(network,player)) return ItemInteractionResult.FAIL;
        if (!MixedGaugeHost.replace(host,slot,type) || !host.addPanel(slot,network)) return ItemInteractionResult.FAIL;
        host.notifyUpdate();
        if (!player.isCreative()) held.shrink(1);
        return ItemInteractionResult.SUCCESS;
    }
}
