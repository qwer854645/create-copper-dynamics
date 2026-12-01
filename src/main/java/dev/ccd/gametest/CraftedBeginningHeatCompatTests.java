package dev.ccd.gametest;

import com.simibubi.create.api.registry.SimpleRegistry;
import dev.ccd.compat.CraftedBeginningHeatCompat;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class CraftedBeginningHeatCompatTests {
    @GameTest(template="empty") public static void releasedCraftedBeginningRegistryProbe(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("createcraftedbeginning")){h.succeed();return;}
        try{
            var api=Class.forName("net.ty.createcraftedbeginning.api.thermoregulatorhandlers.AirtightThermoregulatorHandler");
            var registry=(SimpleRegistry<?,?>)api.getField("REGISTRY").get(null);
            @SuppressWarnings("unchecked") var typed=(SimpleRegistry<net.minecraft.world.level.block.Block,Object>)registry;
            var tank=dev.ccd.CopperDynamics.TANK_BURNER.get();var vanilla=com.simibubi.create.AllBlocks.BLAZE_BURNER.get();
            var heat=api.getMethod("getHeat",net.minecraft.world.level.Level.class,net.minecraft.core.BlockPos.class,net.minecraft.world.level.block.state.BlockState.class);
            var actual=typed.get(tank);var expected=typed.get(vanilla);
            h.assertTrue(actual!=null&&expected!=null,"Released heat handlers missing");
            for(var level:com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.values()){
                Object a=heat.invoke(actual,h.getLevel(),h.absolutePos(net.minecraft.core.BlockPos.ZERO),tank.defaultBlockState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,level));
                Object b=heat.invoke(expected,h.getLevel(),h.absolutePos(net.minecraft.core.BlockPos.ZERO),vanilla.defaultBlockState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,level));
                h.assertTrue(a.equals(b),"Released Crafted Beginning heat differs from native: "+level+" tank="+a+" native="+b);
                org.slf4j.LoggerFactory.getLogger("CCD-CCB-Probe").info("heat={} tank={} native={} handler={}",level,a,b,actual.getClass().getName());
            }
            var before=typed.get(tank);CraftedBeginningHeatCompat.setup();
            h.assertTrue(typed.get(tank)==before,"Existing released handler replaced");
            if(net.neoforged.fml.ModList.get().isLoaded("create_biotech")){
                int checked=0;
                for(var block:net.minecraft.core.registries.BuiltInRegistries.BLOCK){
                    if(!net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("create_biotech")
                        ||!block.defaultBlockState().hasProperty(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL))continue;
                    h.assertTrue(!(block instanceof com.simibubi.create.content.processing.burner.BlazeBurnerBlock),"Fixture must cover independent burner class");
                    var handler=typed.get(block);h.assertTrue(handler!=null,"Independent biotech burner not registered");
                    for(var level:com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.values()){
                        var position=h.absolutePos(net.minecraft.core.BlockPos.ZERO);
                        Object a=heat.invoke(handler,h.getLevel(),position,block.defaultBlockState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,level));
                        Object b=heat.invoke(expected,h.getLevel(),position,vanilla.defaultBlockState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,level));
                        h.assertTrue(a.equals(b),"Biotech heat differs from native: "+level);
                    }
                    checked++;
                }
                h.assertTrue(checked>0,"No independent biotech burner tested");
                org.slf4j.LoggerFactory.getLogger("CCD-CCB-Probe").info("PASS {} independent biotech burner blocks, all heat levels",checked);
            }
            h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="empty") public static void standardHeatPropertyWorksWithoutBurnerInheritance(GameTestHelper h){
        var registry=SimpleRegistry.<net.minecraft.world.level.block.Block,Object>create();
        var independent=net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream()
            .filter(block->!(block instanceof com.simibubi.create.content.processing.burner.BlazeBurnerBlock)
                &&block.defaultBlockState().hasProperty(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL)).findFirst();
        if(independent.isEmpty()){
            h.assertTrue(!net.neoforged.fml.ModList.get().isLoaded("createcraftedbeginning"),"Released photothermal heater fixture missing");h.succeed();return;
        }
        var heater=independent.get();Object handler=new Object();
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,handler,java.util.List.of(heater,net.minecraft.world.level.block.Blocks.STONE))==1,"Independent standard heater was excluded");
        h.assertTrue(registry.get(heater)==handler,"Independent heater handler missing");
        Object specialized=new Object();var existing=SimpleRegistry.<net.minecraft.world.level.block.Block,Object>create();existing.register(heater,specialized);
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(existing,handler,java.util.List.of(heater))==0&&existing.get(heater)==specialized,"Existing independent heater compatibility overwritten");
        h.succeed();
    }
    @GameTest(template="empty") public static void existingProviderHeatIsPreservedAcrossInvalidation(GameTestHelper h){
        var registry=SimpleRegistry.<net.minecraft.world.level.block.Block,Object>create();
        var tank=dev.ccd.CopperDynamics.TANK_BURNER.get();
        Object passive=new Object(),specialized=new Object(),fallback=new Object();
        var selected=new java.util.concurrent.atomic.AtomicReference<>(passive);
        registry.registerProvider(block->block==tank?selected.get():null);
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,fallback,java.util.List.of(tank))==0,"Existing provider was overridden");
        h.assertTrue(registry.get(tank)==passive,"Passive provider changed");
        selected.set(specialized);registry.invalidate();
        h.assertTrue(registry.get(tank)==specialized,"Provider reload was pinned by CCD registration");
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,fallback,java.util.List.of(tank))==0,"Specialized provider was overridden");
        h.succeed();
    }
    @GameTest(template="empty") public static void inheritedBurnersReceiveHeatWithoutReplacingSpecializedHandlers(GameTestHelper h){
        var registry=SimpleRegistry.<net.minecraft.world.level.block.Block,Object>create();
        var nativeBurner=com.simibubi.create.AllBlocks.BLAZE_BURNER.get();
        var tank=dev.ccd.CopperDynamics.TANK_BURNER.get();
        Object specialized=new Object(),handler=new Object();registry.register(nativeBurner,specialized);
        var blocks=java.util.List.of(nativeBurner,tank,net.minecraft.world.level.block.Blocks.STONE);
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,handler,blocks)==1,"Wrong inherited burner count");
        h.assertTrue(registry.get(tank)==handler,"Tank burner not registered");
        h.assertTrue(registry.get(nativeBurner)==specialized,"Specialized handler replaced");
        h.assertTrue(registry.get(net.minecraft.world.level.block.Blocks.STONE)==null,"Non-burner registered");
        h.assertTrue(CraftedBeginningHeatCompat.registerBurners(registry,handler,blocks)==0,"Repeated registration not idempotent");
        h.succeed();
    }
}
