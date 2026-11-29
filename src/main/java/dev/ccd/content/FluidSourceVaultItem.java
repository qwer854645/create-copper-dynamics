package dev.ccd.content;

import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionResult;

public final class FluidSourceVaultItem extends BlockItem {
    public FluidSourceVaultItem(net.minecraft.world.level.block.Block block,Properties properties){super(block,properties);}
    @Override public InteractionResult place(BlockPlaceContext context){
        var level=context.getLevel();var root=context.getClickedPos();var player=context.getPlayer();
        if(!context.canPlace())return InteractionResult.FAIL;
        var collision=player==null?net.minecraft.world.phys.shapes.CollisionContext.empty():net.minecraft.world.phys.shapes.CollisionContext.of(player);
        for(var pos:FluidSourceVaultBlock.volume(root)){
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos)
                ||!level.getBlockState(pos).canBeReplaced()
                ||player!=null&&(!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,context.getClickedFace(),context.getItemInHand())))return InteractionResult.FAIL;
            var part=getBlock().defaultBlockState().setValue(FluidSourceVaultBlock.X,pos.getX()-root.getX()+1)
                .setValue(FluidSourceVaultBlock.Y,pos.getY()-root.getY()).setValue(FluidSourceVaultBlock.Z,pos.getZ()-root.getZ()+1);
            // BlockItem checks only the clicked block; the generated shell must
            // obey the same native entity collision rule before any placement.
            if(!level.isUnobstructed(part,pos,collision))return InteractionResult.FAIL;
        }
        return super.place(context);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,java.util.List<net.minecraft.network.chat.Component> lines,TooltipFlag flag){
        var tag=stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        if(context.registries()!=null&&tag.contains("Tank")) {
            var saved=new net.neoforged.neoforge.fluids.capability.templates.FluidTank(Integer.MAX_VALUE);
            saved.readFromNBT(context.registries(),tag.getCompound("Tank"));
            if(!saved.isEmpty())lines.add(dev.ccd.compat.FluidNames.name(saved.getFluid()));
        }
        lines.add(net.minecraft.network.chat.Component.translatable(tag.getBoolean("Infinite")?"ccd.source_vault.infinite":"ccd.source_vault.progress",tag.getInt("Amount"),FluidSourceVaultBlockEntity.threshold()));
    }
}
