package dev.ccd.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Native bone-meal behaviour and events, without grass spreading or moss terrain conversion. */
public final class FertilizerApplication {
    public static final TagKey<Block> EXCLUDED=TagKey.create(Registries.BLOCK,ResourceLocation.parse("ccd:fertilizer_excluded"));
    private FertilizerApplication() {}
    public static boolean allowed(BlockState state) {
        return !state.is(EXCLUDED) && !(state.getBlock() instanceof GrassBlock)
            && !(state.getBlock() instanceof MossBlock) && state.getBlock() instanceof BonemealableBlock;
    }
    public static boolean apply(ServerLevel level,BlockPos pos) {
        if(!allowed(level.getBlockState(pos)))return false;
        if(!BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL),level,pos,null))return false;
        level.levelEvent(1505,pos,0);
        return true;
    }
}
