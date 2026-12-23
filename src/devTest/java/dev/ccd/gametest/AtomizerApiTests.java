package dev.ccd.gametest;

import dev.ccd.api.AtomizerScripts;
import dev.ccd.atomizing.AtomizingRules;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class AtomizerApiTests {
    @GameTest(template="empty") public static void declinedEntityScriptDoesNotCommitBuiltInMistEffects(GameTestHelper h) throws Exception {
        var pos=new net.minecraft.core.BlockPos(2,2,2);h.setBlock(pos,dev.ccd.CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(dev.ccd.content.FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        atomizer.getAirCurrent().tick();
        AtomizerScripts.entityHandler("ccd:test_mist_commit",context->context.entityType().equals(
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("pig"))?null:AtomizerScripts.damage(0));
        var recipe=new dev.ccd.atomizing.AtomizingRecipe(
            net.neoforged.neoforge.fluids.crafting.FluidIngredient.of(dev.ccd.CCDFluids.SLIME.get()),"",
            new dev.ccd.atomizing.AtomizingRecipe.Consumption(10,20),0,0,java.util.List.of(),
            java.util.List.of(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING,100)),2,
            java.util.List.of(),"ccd:test_mist_commit",20,true);
        var selection=new AtomizingRules.Selection("ccd:test_script_commit",recipe,null,10,20,false);
        var fluid=new net.neoforged.neoforge.fluids.FluidStack(dev.ccd.CCDFluids.SLIME.get(),1000);
        for(var entry:java.util.Map.of("active",(Object)selection,"activeFluid",fluid,"mistActive",true).entrySet()){
            var field=dev.ccd.content.FluidAtomizerBlockEntity.class.getDeclaredField(entry.getKey());field.setAccessible(true);field.set(atomizer,entry.getValue());
        }
        atomizer.getAirCurrent().bounds=new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(4);
        var pig=h.spawn(net.minecraft.world.entity.EntityType.PIG,pos.east());pig.setNoAi(true);
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,pos.west());cow.setNoAi(true);
        float pigHealth=pig.getHealth(),cowHealth=cow.getHealth();
        var pulse=dev.ccd.content.FluidAtomizerBlockEntity.class.getDeclaredMethod("pulseEntities",java.util.List.class);pulse.setAccessible(true);
        pulse.invoke(atomizer,java.util.List.of(pig,cow));
        h.assertTrue(!pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)
            &&!pig.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)&&pig.getHealth()==pigHealth,"Declined script committed mist effects");
        h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)
            &&cow.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)&&cow.getHealth()<cowHealth,"Successful script lost built-in or recipe effects");
        h.succeed();
    }
    @GameTest(template="empty") public static void entityWhitelistAlsoRestrictsBuiltInMistEffects(GameTestHelper h) throws Exception {
        var pos=new net.minecraft.core.BlockPos(2,2,2);h.setBlock(pos,dev.ccd.CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(dev.ccd.content.FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        atomizer.getAirCurrent().tick();
        var recipe=new dev.ccd.atomizing.AtomizingRecipe(
            net.neoforged.neoforge.fluids.crafting.FluidIngredient.of(dev.ccd.CCDFluids.SLIME.get()),"",
            new dev.ccd.atomizing.AtomizingRecipe.Consumption(10,20),0,0,java.util.List.of(),
            java.util.List.of(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING,100)),2,
            java.util.List.of(net.minecraft.resources.ResourceLocation.withDefaultNamespace("cow")),"",20,true);
        var selection=new AtomizingRules.Selection("ccd:test_entity_whitelist",recipe,null,10,20,false);
        var fluid=new net.neoforged.neoforge.fluids.FluidStack(dev.ccd.CCDFluids.SLIME.get(),1000);
        for(var entry:java.util.Map.of("active",(Object)selection,"activeFluid",fluid,"mistActive",true).entrySet()){
            var field=dev.ccd.content.FluidAtomizerBlockEntity.class.getDeclaredField(entry.getKey());field.setAccessible(true);field.set(atomizer,entry.getValue());
        }
        atomizer.getAirCurrent().bounds=new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(4);
        var pig=h.spawn(net.minecraft.world.entity.EntityType.PIG,pos.east());pig.setNoAi(true);
        var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,pos.west());cow.setNoAi(true);
        float pigHealth=pig.getHealth(),cowHealth=cow.getHealth();
        var pulse=dev.ccd.content.FluidAtomizerBlockEntity.class.getDeclaredMethod("pulseEntities",java.util.List.class);pulse.setAccessible(true);
        pulse.invoke(atomizer,java.util.List.of(pig,cow));
        h.assertTrue(!pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)&&!pig.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)&&pig.getHealth()==pigHealth,"Excluded entity received built-in or custom mist effects");
        h.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)&&cow.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)&&cow.getHealth()<cowHealth,"Allowed entity missed built-in or custom mist effects");
        h.succeed();
    }
    @GameTest(template="empty") public static void scriptContextCopiesAndUnknownProcessingType(GameTestHelper h){
        var input=new ItemStack(Items.DIRT,12);
        var context=new AtomizerScripts.ItemContext(input,new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,10),32,net.minecraft.core.BlockPos.ZERO,net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld"));
        context.getInput().shrink(5);context.getFluid().shrink(5);
        h.assertTrue(input.getCount()==12&&context.getInput().getCount()==12&&context.getFluid().getAmount()==10,"Script context exposes mutable cargo");
        long revision=AtomizingRules.revision();
        AtomizerScripts.itemHandler("ccd:test_copy",ctx->AtomizerScripts.output(new ItemStack(Items.CLAY_BALL,ctx.getInput().getCount())));
        h.assertTrue(AtomizingRules.revision()>revision,"Handler replacement did not invalidate processing");
        var result=AtomizerScripts.processItem("ccd:test_copy",context);result.outputs().getFirst().shrink(10);
        h.assertTrue(result.outputs().getFirst().getCount()==12,"Returned result shares mutable stacks");
        h.assertTrue(AtomizingRules.parseType("example:missing")==null,"Unknown fan type not safely ignored");
        h.succeed();
    }
}
