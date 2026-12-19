package dev.ccd.atomizing;

import dev.ccd.CopperDynamics;
import dev.ccd.content.FertilizerApplication;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;

public final class IrrigationRules {
    private IrrigationRules() {}
    private record Application(BlockPos pos,ResourceLocation recipe) {}
    private static final Map<ServerLevel,Map<Application,Long>> LAST=new WeakHashMap<>();
    public static List<RecipeHolder<IrrigationRecipe>> matching(ServerLevel level,FluidStack fluid){
        return level.getRecipeManager().getAllRecipesFor(CopperDynamics.IRRIGATION_TYPE.get()).stream()
            .filter(holder->holder.value().fluid().test(fluid))
            .sorted(Comparator.<RecipeHolder<IrrigationRecipe>>comparingInt(h->h.value().priority()).reversed().thenComparing(h->h.id().toString())).toList();
    }
    public static boolean hasRules(net.minecraft.world.level.Level level,FluidStack fluid){
        return level!=null&&level.getRecipeManager().getAllRecipesFor(CopperDynamics.IRRIGATION_TYPE.get()).stream().anyMatch(h->h.value().fluid().test(fluid));
    }
    public static void apply(ServerLevel level,BlockPos pos,int exposure,List<RecipeHolder<IrrigationRecipe>> rules){
        for(var holder:rules){
            var rule=holder.value();var state=level.getBlockState(pos);
            boolean matches=rule.targetTag()?state.is(TagKey.create(Registries.BLOCK,rule.target())):
                BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(rule.target());
            if(!matches||exposure<rule.interval())continue;
            var history=LAST.computeIfAbsent(level,ignored->new HashMap<>());
            long now=level.getGameTime();history.entrySet().removeIf(e->now-e.getValue()>=72000);
            var key=new Application(pos.immutable(),holder.id());
            if(history.containsKey(key)&&now-history.get(key)<rule.interval())continue;
            history.put(key,now);
            switch(rule.action()){
                case "bonemeal"->FertilizerApplication.apply(level,pos);
                case "extinguish"->{
                    if(state.is(net.minecraft.tags.BlockTags.FIRE))level.removeBlock(pos,false);
                    else if(state.hasProperty(BlockStateProperties.LIT)&&state.getValue(BlockStateProperties.LIT)){
                        if(state.getBlock() instanceof CampfireBlock)CampfireBlock.dowse(null,level,pos,state);
                        level.setBlockAndUpdate(pos,state.setValue(BlockStateProperties.LIT,false));
                    }
                }
                case "ignite"->{if(state.hasProperty(BlockStateProperties.LIT))level.setBlockAndUpdate(pos,state.setValue(BlockStateProperties.LIT,true));}
                case "transform"->{if(rule.result().isPresent()){
                    var result=rule.result().get();
                    // Do not silently destroy machine inventories or retained block-entity data.
                    if(state.hasBlockEntity()||result.hasBlockEntity())continue;
                    for(var name:rule.copyProperties()){
                        var from=state.getBlock().getStateDefinition().getProperty(name);
                        var to=result.getBlock().getStateDefinition().getProperty(name);
                        if(from!=null&&to!=null)result=copy(state,result,from,to);
                    }
                    level.setBlockAndUpdate(pos,result);
                }}
                default->throw new IllegalStateException("Unsupported irrigation action");
            }
            return; // Highest-priority eligible rule owns this target.
        }
    }
    private static <T extends Comparable<T>,U extends Comparable<U>> BlockState copy(BlockState from,BlockState to,
        net.minecraft.world.level.block.state.properties.Property<T> source,net.minecraft.world.level.block.state.properties.Property<U> target){
        var value=target.getValue(source.getName(from.getValue(source)));
        return value.isPresent()?to.setValue(target,value.get()):to;
    }
}
