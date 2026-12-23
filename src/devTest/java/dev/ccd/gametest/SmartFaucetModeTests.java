package dev.ccd.gametest;

import dev.ccd.CopperDynamics;
import dev.ccd.content.SmartFaucetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class SmartFaucetModeTests {
    @GameTest(template="empty") public static void filterSlotMatchesPanelInEveryFacing(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.SMART_FAUCET.get());
        var faucet=(SmartFaucetBlockEntity)h.getBlockEntity(pos);
        var filter=faucet.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE);
        var slot=(com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform.Sided)filter.getSlotPositioning();
        for(var face:net.minecraft.core.Direction.Plane.HORIZONTAL){
            var state=faucet.getBlockState().setValue(dev.ccd.content.FaucetBlock.FACING,face);
            var actual=slot.fromSide(face).getLocalOffset(h.getLevel(),h.absolutePos(pos),state);
            var expected=new net.minecraft.world.phys.Vec3(.5+face.getStepX()*5.01/16,6/16.0,.5+face.getStepZ()*5.01/16);
            h.assertTrue(actual.distanceTo(expected)<.0001,"Filter slot misses panel: "+face+" / "+actual);
            for(var side:net.minecraft.core.Direction.values())
                h.assertTrue(slot.fromSide(side).shouldRender(h.getLevel(),h.absolutePos(pos),state)==(side==face),"Filter appears on wrong face");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void fillingOutputFiltersFollowNativeRecipeOrderAndConsumedAmount(GameTestHelper h){
        var manager=h.getLevel().getRecipeManager();var original=java.util.List.copyOf(manager.getRecipes());
        try{
            var diamondId=net.minecraft.resources.ResourceLocation.parse("ccd:test_fill_diamond");
            var emeraldId=net.minecraft.resources.ResourceLocation.parse("ccd:test_fill_emerald");
            var diamond=new com.simibubi.create.content.processing.recipe.StandardProcessingRecipe.Builder<com.simibubi.create.content.fluids.transfer.FillingRecipe>(
                com.simibubi.create.content.fluids.transfer.FillingRecipe::new,diamondId)
                .require(Items.BEDROCK).require(net.minecraft.world.level.material.Fluids.WATER,1000).output(Items.DIAMOND).build();
            var emerald=new com.simibubi.create.content.processing.recipe.StandardProcessingRecipe.Builder<com.simibubi.create.content.fluids.transfer.FillingRecipe>(
                com.simibubi.create.content.fluids.transfer.FillingRecipe::new,emeraldId)
                .require(Items.BEDROCK).require(net.minecraft.world.level.material.Fluids.WATER,250).output(Items.EMERALD).build();
            var recipes=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>();
            for(var holder:original)if(holder.value().getType()!=com.simibubi.create.AllRecipeTypes.FILLING.getType())recipes.add(holder);
            // Raw insertion order intentionally opposes native result ordering.
            recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(emeraldId,emerald));
            recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(diamondId,diamond));manager.replaceRecipes(recipes);
            net.minecraft.world.item.crafting.RecipeType<com.simibubi.create.content.fluids.transfer.FillingRecipe> type=com.simibubi.create.AllRecipeTypes.FILLING.getType();
            h.assertTrue(manager.getAllRecipesFor(type).getFirst().id().equals(emeraldId),"Fixture did not preserve raw recipe order");
            var input=new ItemStack(Items.BEDROCK);
            var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
            int required=com.simibubi.create.content.fluids.spout.FillingBySpout.getRequiredAmountForItem(h.getLevel(),input,water);
            h.assertTrue(required==1000,"Native recipe choice changed");
            h.assertTrue(dev.ccd.logistics.FillingOutputFilter.accepts(h.getLevel(),input,water,required,s->s.is(Items.DIAMOND)),"Native first output was rejected");
            h.assertTrue(!dev.ccd.logistics.FillingOutputFilter.accepts(h.getLevel(),input,water,required,s->s.is(Items.EMERALD)),"Non-selected output was accepted");
            h.assertTrue(dev.ccd.logistics.FillingOutputFilter.accepts(h.getLevel(),input,water,250,s->s.is(Items.EMERALD)),"Preview ignored consumed amount");
            var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.SMART_FAUCET.get());
            var faucet=(SmartFaucetBlockEntity)h.getBlockEntity(pos);faucet.setOutputMode(true);
            var filter=faucet.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE);
            filter.setFilter(new ItemStack(Items.DIAMOND));
            h.assertTrue(faucet.acceptsFillingOutput(input,water,required),"Smart faucet diverged from native selection");
            h.setBlock(pos.east(),CopperDynamics.FLUID_ARM.get());
            var arm=(dev.ccd.content.FluidArmBlockEntity)h.getBlockEntity(pos.east());arm.setFillingMode(true);
            arm.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.DIAMOND));
            h.assertTrue(arm.acceptsFilling(input,water,required),"Fluid arm diverged from native selection");
            h.assertTrue(input.getCount()==1&&water.getAmount()==1000,"Preflight mutated inputs");
            var actual=com.simibubi.create.content.fluids.spout.FillingBySpout.fillItem(h.getLevel(),required,input.copy(),water.copy());
            h.assertTrue(actual.is(Items.DIAMOND),"Native execution disagreed with the accepted output");
            h.succeed();
        }finally{manager.replaceRecipes(original);}
    }
    @GameTest(template="empty") public static void outputFilterPreflightAndPersistence(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.SMART_FAUCET.get());
        var faucet=(SmartFaucetBlockEntity)h.getBlockEntity(pos);
        var filter=faucet.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE);
        var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        var bottle=new ItemStack(Items.GLASS_BOTTLE);
        h.assertTrue(!faucet.outputMode(),"Default fluid mode changed");
        faucet.setOutputMode(true);filter.setFilter(new ItemStack(Items.DIAMOND));
        h.assertTrue(!faucet.acceptsFillingOutput(bottle,water,250),"Wrong output filter accepted bottle");
        h.assertTrue(water.getAmount()==1000&&bottle.getCount()==1,"Preflight consumed inputs");
        filter.setFilter(net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER));
        h.assertTrue(faucet.acceptsFillingOutput(bottle,water,250),"Water bottle target rejected");
        var saved=faucet.saveWithFullMetadata(h.getLevel().registryAccess());
        faucet.setOutputMode(false);faucet.loadWithComponents(saved,h.getLevel().registryAccess());
        h.assertTrue(faucet.outputMode(),"Mode did not survive save/load");
        filter.setFilter(ItemStack.EMPTY);
        h.assertTrue(faucet.acceptsFillingOutput(bottle,water,250),"Empty filter blocked output");
        h.succeed();
    }
}
