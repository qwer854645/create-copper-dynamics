package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.api.FluidProcessingMappings;
import dev.ccd.content.FluidAtomizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class AtomizerCycleTests {
    @GameTest(template="empty")
    public static void gogglesAlwaysShowCurrentProcessWhileIdle(GameTestHelper h){
        h.assertTrue(dev.ccd.compat.ProcessingNames.describe(null).getString().contains("No Available Process"),"Empty atomizer lacks process status");
        var current=dev.ccd.atomizing.AtomizingRules.candidates(h.getLevel(),new FluidStack(Fluids.WATER,1000)).getFirst();
        h.assertTrue(dev.ccd.compat.ProcessingNames.describe(current).getString().contains("Create: Bulk Washing"),"Default process missing or unformatted");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void customRecipesKeepIndependentIdentityAndParameters(GameTestHelper h){
        var manager=h.getLevel().getRecipeManager();
        var original=java.util.List.copyOf(manager.getRecipes());
        try{
            var ingredient=net.neoforged.neoforge.fluids.crafting.FluidIngredient.of(Fluids.WATER);
            var item=new dev.ccd.atomizing.AtomizingRecipe.ItemRule(net.minecraft.world.item.crafting.Ingredient.of(Items.COBBLESTONE),
                java.util.List.of(new dev.ccd.atomizing.AtomizingRecipe.Output(new ItemStack(Items.DIAMOND),1)),37,"");
            var first=new dev.ccd.atomizing.AtomizingRecipe(ingredient,"",new dev.ccd.atomizing.AtomizingRecipe.Consumption(17,23),900,16,
                java.util.List.of(item),java.util.List.of(),2,java.util.List.of(),"test_entity",19,true);
            var second=new dev.ccd.atomizing.AtomizingRecipe(ingredient,"",new dev.ccd.atomizing.AtomizingRecipe.Consumption(31,41),800,32,
                java.util.List.of(item),java.util.List.of(),4,java.util.List.of(),"test_other",29,true);
            var all=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(original);
            all.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("ccd:test_custom_a"),first));
            all.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("ccd:test_custom_b"),second));
            manager.replaceRecipes(all);dev.ccd.atomizing.AtomizingRules.invalidate();
            var options=dev.ccd.atomizing.AtomizingRules.candidates(h.getLevel(),new FluidStack(Fluids.WATER,1000));
            h.assertTrue(options.get(0).recipe()==first && options.get(1).recipe()==second,"Custom recipe priority or identity lost");
            h.assertTrue(!options.get(0).key().equals(options.get(1).key()),"Shared adapter collapsed distinct recipes");
            h.assertTrue(options.get(1).amount()==31 && options.get(1).interval()==41 && options.get(1).recipe().minimumRpm()==32,"Custom parameters lost");
            var pos=new BlockPos(2,1,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
            var be=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
            h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),null).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            be.cycleProcessing();h.assertTrue(be.selectedProcessing().equals("ccd:test_custom_b"),"Custom recipe not selectable");
            var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(be.selectedProcessing().equals("ccd:test_custom_b"),"Custom selection not persisted");
        }finally{manager.replaceRecipes(original);dev.ccd.atomizing.AtomizingRules.invalidate();}
        h.succeed();
    }
    @GameTest(template="empty")
    public static void compatibleSnowAndSandCandidatesAreAvailable(GameTestHelper h){
        var snow=dev.ccd.atomizing.AtomizingRules.candidates(h.getLevel(),new FluidStack(dev.ccd.CCDFluids.powderSnow(),1000));
        var sand=dev.ccd.atomizing.AtomizingRules.candidates(h.getLevel(),new FluidStack(dev.ccd.CCDFluids.QUICKSAND.get(),1000));
        for(var id:java.util.List.of("create_dragons_plus:freezing","dndesires:freezing","garnished:freezing","create_more_catalysts:snow_flow")){
            var key=net.minecraft.resources.ResourceLocation.parse(id);
            var registry=com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE;
            if(registry.containsKey(key))h.assertTrue(snow.stream().anyMatch(s->s.type()==registry.get(key)),"Missing snow candidate "+id);
        }
        for(var id:java.util.List.of("create_dragons_plus:sanding","dndesires:sanding","create_more_catalysts:sand_blow")){
            var key=net.minecraft.resources.ResourceLocation.parse(id);
            var registry=com.simibubi.create.api.registry.CreateBuiltInRegistries.FAN_PROCESSING_TYPE;
            if(registry.containsKey(key))h.assertTrue(sand.stream().anyMatch(s->s.type()==registry.get(key)),"Missing sand candidate "+id);
        }
        h.assertTrue(snow.stream().map(s->s.type()).distinct().count()==snow.size(),"Duplicate snow candidates");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void pulsesCycleExtensibleMappingsAndRespectFilter(GameTestHelper h){
        String a="ccd:test_cycle_a",b="ccd:test_cycle_b";
        try{
            FluidProcessingMappings.register(a,"minecraft:water","create:smoking",200);
            FluidProcessingMappings.register(b,"minecraft:water","create:haunting",100);
            var pos=new BlockPos(2,1,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
            var be=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
            var fluid=new FluidStack(Fluids.WATER,1000);
            h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),null).fill(fluid,FluidAction.EXECUTE);
            var options=dev.ccd.atomizing.AtomizingRules.candidates(h.getLevel(),fluid);
            h.assertTrue(options.size()>=2,"Multiple API mappings were lost");
            h.setBlock(pos.east(),Blocks.REDSTONE_BLOCK);
            h.assertTrue(be.selectedProcessing().equals("create:haunting"),"Rising edge did not select next process");
            var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
            be.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(be.selectedProcessing().equals("create:haunting"),"Selection lost on reload");
            be.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.IRON_INGOT));
            h.setBlock(pos.east(),Blocks.AIR);h.setBlock(pos.east(),Blocks.REDSTONE_BLOCK);
            h.assertTrue(be.selectedProcessing().equals("create:haunting"),"Filter failed to block cycling");
            be.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE).setFilter(ItemStack.EMPTY);
            for(int i=0;i<options.size();i++){h.setBlock(pos.east(),Blocks.AIR);h.setBlock(pos.east(),Blocks.REDSTONE_BLOCK);}
            h.assertTrue(be.selectedProcessing().equals("create:haunting"),"Cycle did not wrap");
        }finally{FluidProcessingMappings.remove(a);FluidProcessingMappings.remove(b);}
        h.succeed();
    }
}
