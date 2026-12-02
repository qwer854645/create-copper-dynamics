package dev.ccd.gametest;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class FluidCatalystRevisionTests {
    @GameTest(template="empty",timeoutTicks=450) public static void soulHealingDoesNotAccumulateOutsideFluid(GameTestHelper h){
        var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("soul_stripping_reagent")).findFirst().orElseThrow();
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);cow.setNoAi(true);cow.setHealth(5);
        dev.ccd.compat.FluidWorldEffects.apply(cow,medium.type.get(),true);
        h.runAfterDelay(400,()->{
            dev.ccd.compat.FluidWorldEffects.apply(cow,medium.type.get(),true);
            h.assertTrue(cow.getHealth()==5,"Healing accumulated while outside fluid");h.succeed();
        });
    }
    @GameTest(template="empty") public static void nativeBulkFluidBucketRecipesLoad(GameTestHelper h){
        for(var spec:java.util.List.of(new String[]{"createnuclear","enriched/enriching_reagent","minecraft:lava_bucket","ccd:enriching_reagent_bucket"},new String[]{"createnetherindustry","soul_stripping/soul_stripping_reagent","createnetherindustry:thin_soul_fluid_bucket","ccd:soul_stripping_reagent_bucket"})){
            if(!net.neoforged.fml.ModList.get().isLoaded(spec[0]))continue;
            var recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ccd",spec[1])).orElseThrow().value();
            var input=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(spec[2]));
            h.assertTrue(recipe.getIngredients().size()==1&&recipe.getIngredients().getFirst().test(new net.minecraft.world.item.ItemStack(input)),"Bulk input mismatch: "+spec[1]);
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(recipe.getResultItem(h.getLevel().registryAccess()).getItem()).toString().equals(spec[3]),"Bulk output mismatch: "+spec[1]);
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=450) public static void soulStrippingHealsUndeadAndHurtsLivingAtSameInterval(GameTestHelper h){
        var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("soul_stripping_reagent")).findFirst().orElseThrow();
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,2,2,2);cow.setNoAi(true);cow.setHealth(5);
        cow.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS,1000));
        dev.ccd.compat.FluidWorldEffects.apply(cow,medium.type.get(),true);
        h.assertTrue(!cow.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS)&&cow.getHealth()==5,"Soul fluid did not cleanse without immediate healing");
        var zombie=h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE,4,2,2);zombie.setNoAi(true);zombie.setInvulnerable(false);zombie.setHealth(5);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_HELMET));
        float health=zombie.getHealth();dev.ccd.compat.FluidWorldEffects.apply(zombie,medium.type.get(),true);
        h.assertTrue(zombie.getHealth()==health,"Soul fluid changed undead health before interval");
        h.runAfterDelay(20,()->{
            dev.ccd.compat.FluidWorldEffects.apply(cow,medium.type.get(),true);
            dev.ccd.compat.FluidWorldEffects.apply(zombie,medium.type.get(),true);
            h.assertTrue(cow.getHealth()==5&&zombie.getHealth()==5,"Soul health effect triggered before two seconds");
        });
        h.runAfterDelay(40,()->{
            dev.ccd.compat.FluidWorldEffects.apply(cow,medium.type.get(),true);
            dev.ccd.compat.FluidWorldEffects.apply(zombie,medium.type.get(),true);
            h.assertTrue(cow.getHealth()==4,"Living creature did not lose one health after two seconds");
            h.assertTrue(zombie.getHealth()==6,"Undead did not recover one health after two seconds");h.succeed();
        });
    }
    @GameTest(template="empty") public static void revisedMixingKeepsRequiredCatalysts(GameTestHelper h){
        var registry=h.getLevel().registryAccess();var pos=new net.minecraft.core.BlockPos(3,2,3);
        for(var name:java.util.List.of("purifying_solution","conduit_energy_fluid","soul_stripping_reagent")){
            var found=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ccd","mixing/"+name));
            if(found.isEmpty())continue;
            var recipe=(com.simibubi.create.content.processing.basin.BasinRecipe)found.get().value();
            h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);h.setBlock(pos,com.simibubi.create.AllBlocks.BASIN.get());
            h.setBlock(pos.below(),com.simibubi.create.AllBlocks.BLAZE_BURNER.getDefaultState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING));
            var be=(com.simibubi.create.content.processing.basin.BasinBlockEntity)h.getBlockEntity(pos);
            int slot=0;net.minecraft.world.item.ItemStack catalyst=net.minecraft.world.item.ItemStack.EMPTY;
            String id=switch(name){case "purifying_solution"->"minecraft:nether_star";case "conduit_energy_fluid"->"minecraft:heart_of_the_sea";default->"createnetherindustry:mysterious_ancient_mechanism";};
            for(var ingredient:recipe.getIngredients()){
                var stack=ingredient.getItems()[0].copy();be.inputInventory.setStackInSlot(slot++,stack);
                if(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(id))catalyst=stack.copy();
            }
            for(var fluid:recipe.getFluidIngredients())be.inputTank.getCapability().fill(fluid.getFluids()[0].copy(),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(!catalyst.isEmpty(),"Catalyst missing: "+name);
            h.assertTrue(com.simibubi.create.content.processing.basin.BasinRecipe.apply(be,recipe),"Recipe failed: "+name);
            int remaining=0;for(int i=0;i<be.inputInventory.getSlots();i++)remaining+=be.inputInventory.getStackInSlot(i).getCount();
            h.assertTrue(remaining==1,"Catalyst consumed or ordinary inputs retained: "+name);h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }
}
