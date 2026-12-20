package dev.ccd.content;

import com.simibubi.create.content.fluids.drain.ItemDrainBlock;
import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SmartItemDrainBlock extends ItemDrainBlock {
    public SmartItemDrainBlock(Properties properties){super(properties.isRedstoneConductor((state,level,pos)->false));}
    @Override public BlockEntityType<? extends ItemDrainBlockEntity> getBlockEntityType(){return CopperDynamics.SMART_ITEM_DRAIN_BE.get();}
    @Override protected net.minecraft.world.ItemInteractionResult tryExchange(net.minecraft.world.level.Level level,
        net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.item.ItemStack stack,ItemDrainBlockEntity drain){
        if(drain instanceof SmartItemDrainBlockEntity smart){
            if(!dev.ccd.CCDFeatures.enabled(smart.getBlockState()))return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if(smart.exchange(player,hand,stack))return net.minecraft.world.ItemInteractionResult.SUCCESS;
            return com.simibubi.create.content.fluids.transfer.GenericItemEmptying.canItemBeEmptied(level,stack)
                ?net.minecraft.world.ItemInteractionResult.SUCCESS:net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return super.tryExchange(level,player,hand,stack,drain);
    }
}
