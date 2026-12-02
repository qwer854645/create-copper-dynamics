package dev.ccd.gametest;

import dev.ccd.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class ContentSwitchTests {
    @GameTest(template="empty") public static void cachedHatchInteractionStopsWhenDisabled(GameTestHelper h){
        var pos=new BlockPos(2,2,2);var side=net.minecraft.core.Direction.NORTH;
        h.setBlock(pos.relative(side),com.simibubi.create.AllBlocks.FLUID_TANK.get());
        h.setBlock(pos,CopperDynamics.FLUID_HATCH.get().defaultBlockState().setValue(dev.ccd.content.FluidHatchBlock.FACING,side));
        var hatch=(dev.ccd.content.FluidHatchBlockEntity)h.getBlockEntity(pos);
        var cached=hatch.interactionHandler(null);
        var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        h.assertTrue(cached.fill(water,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==1000,"Hatch fixture could not fill");
        var setting=CCDFeatures.CONTENT.get("fluid_hatch");boolean before=setting.get();
        try{
            setting.set(false);setting.clearCache();
            for(var action:net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.values()){
                h.assertTrue(cached.fill(water,action)==0,"Disabled hatch accepted fluid");
                h.assertTrue(cached.drain(water,action).isEmpty()&&cached.drain(1000,action).isEmpty(),"Disabled hatch drained fluid");
            }
            setting.set(true);setting.clearCache();
            h.assertTrue(cached.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount()==1000,"Hatch did not preserve cargo or recover");
        }finally{setting.set(before);setting.clearCache();}h.succeed();
    }
    @GameTest(template="empty") public static void cachedSmartTankHandlerStopsTransfersWhenDisabled(GameTestHelper h){
        var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        for(String id:java.util.List.of("smart_fluid_tank","horizontal_smart_fluid_tank")){
            var setting=CCDFeatures.CONTENT.get(id);boolean before=setting.get();
            var pos=new BlockPos(2,2,2);
            try{
                setting.set(true);setting.clearCache();
                h.setBlock(pos,id.equals("smart_fluid_tank")?CopperDynamics.SMART_FLUID_TANK.get():CopperDynamics.HORIZONTAL_SMART_TANK.get());
                var tank=(dev.ccd.content.SmartFluidTankBlockEntity)h.getBlockEntity(pos);
                var cached=tank.inventory;
                h.assertTrue(cached.fill(water,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==1000,"Enabled fixture did not fill");
                setting.set(false);setting.clearCache();
                for(var action:net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.values()){
                    h.assertTrue(cached.fill(water,action)==0,"Cached disabled tank still accepted fluid");
                    h.assertTrue(cached.drain(water,action).isEmpty()&&cached.drain(1000,action).isEmpty(),"Cached disabled tank released cargo");
                }
                h.assertTrue(cached.amount()==1000,"Disabling tank lost cargo");
                setting.set(true);setting.clearCache();
                h.assertTrue(cached.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount()==1000,"Re-enabled cached tank stayed locked");
            }finally{setting.set(before);setting.clearCache();h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);}
        }h.succeed();
    }
    @GameTest(template="empty") public static void mountedTanksKeepTheirOwnContentSwitchAfterReload(GameTestHelper h){
        for(String id:java.util.List.of("smart_fluid_tank","horizontal_smart_fluid_tank")){
            var otherId=id.equals("smart_fluid_tank")?"horizontal_smart_fluid_tank":"smart_fluid_tank";
            var setting=CCDFeatures.CONTENT.get(id);var other=CCDFeatures.CONTENT.get(otherId);
            boolean previous=setting.get(),previousOther=other.get();
            try{
                setting.set(true);setting.clearCache();other.set(true);other.clearCache();
                var block=id.equals("smart_fluid_tank")?CopperDynamics.SMART_FLUID_TANK.get():CopperDynamics.HORIZONTAL_SMART_TANK.get();
                var pos=new BlockPos(2,2,2);h.setBlock(pos,block);
                var tank=(dev.ccd.content.SmartFluidTankBlockEntity)h.getBlockEntity(pos);
                var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
                tank.inventory.fill(water,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                var type=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType.REGISTRY.get(block);
                var mounted=type.mount(h.getLevel(),h.getBlockState(pos),h.absolutePos(pos),tank);
                h.assertTrue(mounted!=null,"Mounted tank missing");
                var ops=net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,h.getLevel().registryAccess());
                var encoded=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorage.CODEC.encodeStart(ops,mounted).getOrThrow();
                setting.set(false);setting.clearCache();
                var restored=com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorage.CODEC.parse(ops,encoded).getOrThrow();
                for(var action:net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.values()){
                    h.assertTrue(restored.fill(water,action)==0,"Disabled mounted tank accepted fluid: "+id);
                    h.assertTrue(restored.drain(500,action).isEmpty()&&restored.drain(water,action).isEmpty(),"Disabled mounted tank released fluid: "+id);
                }
                h.assertTrue(restored.getFluidInTank(0).getAmount()==1000,"Disabled mounted tank lost cargo");
                var sibling=new dev.ccd.logistics.SmartTankMountedStorage(8000,8,java.util.List.of(water),otherId);
                h.assertTrue(sibling.drain(500,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).getAmount()==500,"Independent tank switch disabled another type");
                restored.unmount(h.getLevel(),h.getBlockState(pos),h.absolutePos(pos),tank);
                h.assertTrue(tank.inventory.amount()==1000,"Disabled mounted tank could not restore cargo on landing");
                setting.set(true);setting.clearCache();
                h.assertTrue(restored.drain(500,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount()==500,"Re-enabled mounted tank remained locked");
                h.getLevel().removeBlockEntity(h.absolutePos(pos));h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);
            }finally{setting.set(previous);setting.clearCache();other.set(previousOther);other.clearCache();}
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void disabledGratesStopAutomaticTransferAndEnvironmentalCollection(GameTestHelper h) {
        for(String id:java.util.List.of("copper_collection_grate","smart_collection_grate")) {
            var block=id.equals("copper_collection_grate")?CopperDynamics.COPPER_COLLECTION_GRATE.get():CopperDynamics.SMART_COLLECTION_GRATE.get();
            var pos=new BlockPos(1,2,2);
            // Select a position scheduled to work now, so the test exercises the
            // actual transfer path instead of passing because of its cooldown.
            while(Math.floorMod(h.getLevel().getGameTime()+h.absolutePos(pos).asLong(),5)!=0)pos=pos.east();
            h.setBlock(pos,block);h.setBlock(pos.below(),com.simibubi.create.AllBlocks.FLUID_TANK.get());
            var grate=(dev.ccd.content.CopperCollectionGrateBlockEntity)h.getBlockEntity(pos);
            var target=(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity)h.getBlockEntity(pos.below());
            grate.inventory().fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            var setting=CCDFeatures.CONTENT.get(id);boolean previous=setting.get();
            try {
                setting.set(false);setting.clearCache();
                grate.tick();
                grate.collectEnvironmental(net.minecraft.world.level.material.Fluids.WATER,250);
                h.assertTrue(grate.inventory().getFluidAmount()==1000,"Disabled grate changed its inventory: "+id);
                h.assertTrue(target.getTankInventory().getFluidInTank(0).isEmpty(),"Disabled grate still pushed fluid downward: "+id);
            }finally{setting.set(previous);setting.clearCache();}
            h.setBlock(pos,net.minecraft.world.level.block.Blocks.AIR);
            h.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void originalBurnerPipeSwitchKeepsArmFallback(GameTestHelper h){
        var pos=new BlockPos(2,1,2);h.setBlock(pos,com.simibubi.create.AllBlocks.BLAZE_BURNER.getDefaultState()
            .setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SMOULDERING));
        var setting=CCDFeatures.CONTENT.get("vanilla_burner_pipe_fueling");boolean previous=setting.get();
        try{
            setting.set(false);setting.clearCache();h.getLevel().invalidateCapabilities(h.absolutePos(pos));
            var exposed=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),net.minecraft.core.Direction.UP);
            h.assertTrue(!(exposed instanceof dev.ccd.compat.SuperLavaFuel),"Disabled original burner exposed CCD pipe interface");
            h.assertTrue(dev.ccd.logistics.FluidArmPoint.interactionHandler(h.getLevel(),h.absolutePos(pos),net.minecraft.core.Direction.UP)!=null,"Pipe switch disabled arm fallback");
            setting.set(true);setting.clearCache();h.getLevel().invalidateCapabilities(h.absolutePos(pos));
            h.assertTrue(h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(pos),net.minecraft.core.Direction.UP)!=null,"Enabled original burner lost pipe interface");
        }finally{setting.set(previous);setting.clearCache();h.getLevel().invalidateCapabilities(h.absolutePos(pos));}
        h.succeed();
    }
    @GameTest(template="empty") public static void compatFluidAutomaticAndOverrideModes(GameTestHelper h){
        for(var entry:CCDFeatures.COMPAT_FLUID_MODES.entrySet()){
            var setting=entry.getValue();var previous=setting.get();
            try{
                setting.set(CCDFeatures.CompatFluidMode.AUTO);setting.clearCache();
                h.assertTrue(CCDFeatures.enabled(entry.getKey())==net.neoforged.fml.ModList.get().isLoaded(CCDFeatures.COMPAT_FLUID_MODS.get(entry.getKey())),"AUTO did not follow addon presence");
                setting.set(CCDFeatures.CompatFluidMode.ENABLED);setting.clearCache();
                h.assertTrue(CCDFeatures.enabled(entry.getKey()),"Explicit enable ignored");
                setting.set(CCDFeatures.CompatFluidMode.DISABLED);setting.clearCache();
                h.assertTrue(!CCDFeatures.enabled(entry.getKey()),"Explicit disable ignored");
            }finally{setting.set(previous);setting.clearCache();}
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void independentSwitchRetainsSavedContent(GameTestHelper h) {
        var pos=new BlockPos(2,1,2);
        h.setBlock(pos,CopperDynamics.BUFFER_PUMP.get());
        var pump=(dev.ccd.content.BufferPumpBlockEntity)h.getBlockEntity(pos);
        pump.buffer.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        var setting=CCDFeatures.CONTENT.get("buffer_pump");
        boolean before=setting.get();
        try {
            setting.set(false);
            setting.clearCache();
            h.assertTrue(!CCDFeatures.enabled(pump.getBlockState()),"Feature identity did not disable buffer");
            h.getLevel().invalidateCapabilities(h.absolutePos(pos));
            pump.tick();
            h.assertTrue(h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                h.absolutePos(pos),null)==null,"Disabled buffer still exposes machine capability");
            h.assertTrue(pump.buffer.getFluidAmount()==1000,"Disabled device lost saved contents");
            h.assertTrue(CCDFeatures.enabled("fluid_packager"),"Independent setting disabled another feature");
            h.assertTrue(!new FeatureEnabledCondition("buffer_pump").test(net.neoforged.neoforge.common.conditions.ICondition.IContext.EMPTY),"Disabled recipe condition passed");
        } finally {setting.set(before);setting.clearCache();h.getLevel().invalidateCapabilities(h.absolutePos(pos));}
        h.assertTrue(pump.buffer.getFluidAmount()==1000,"Re-enabling changed stored fluid");
        h.succeed();
    }
    @GameTest(template="empty") public static void defaultFeatureMappings(GameTestHelper h) {
        h.assertTrue(!CCDFeatures.REBIRTH_NAME.getDefault(),"Easter egg must be off by default");
        h.assertTrue(CCDFeatures.CONTENT.size()+CCDFeatures.COMPAT_FLUID_MODES.size()==48,"Content switch coverage changed: "+(CCDFeatures.CONTENT.size()+CCDFeatures.COMPAT_FLUID_MODES.size()));
        h.assertTrue(!CCDFeatures.CONTENT.get("vanilla_burner_pipe_fueling").getDefault(),"Vanilla burner pipe fueling must default off");
        h.assertTrue(CCDFeatures.CONTENT.get("omni_pump").getDefault(),"Omni pump must default to enabled");
        for(var mode:CCDFeatures.COMPAT_FLUID_MODES.values())h.assertTrue(mode.getDefault()==CCDFeatures.CompatFluidMode.ENABLED,"Compat fluids must default to ENABLED");
        for(String standalone:java.util.List.of("seething_reagent","powder_snow","quicksand"))
            h.assertTrue(CCDFeatures.feature(standalone).equals(standalone)&&CCDFeatures.CONTENT.containsKey(standalone),"Standalone fluid lost its switch");
        for(var entry:CCDFeatures.CONTENT.entrySet())h.assertTrue(entry.getValue().getDefault()==!CCDFeatures.DEFAULT_DISABLED.contains(entry.getKey()),"Incorrect content default: "+entry.getKey());
        h.assertTrue(CCDFeatures.feature("flowing_smoking_fluid").equals("base_fluids"),"Flowing identity mismatch");
        for(var entry:CCDFeatures.FLUID_CATEGORIES.entrySet()) {
            h.assertTrue(CCDFeatures.feature(entry.getKey()+"_bucket").equals(entry.getValue()),"Bucket category mismatch");
            h.assertTrue(CCDFeatures.feature("flowing_"+entry.getKey()).equals(entry.getValue()),"Fluid category mismatch");
        }
        h.assertTrue(CCDFeatures.feature("brass_package_10x8").equals("composite_package"),"Package variant mismatch");
        h.succeed();
    }
    @GameTest(template="empty") public static void configuredSmokingRecipeAndTagAgree(GameTestHelper h) {
        boolean enabled=CCDFeatures.enabled("smoking_fluid");
        boolean recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ccd:mixing/smoking_fluid")).isPresent();
        var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
        var pos=new BlockPos(2,1,2);h.setBlock(pos,medium.block.get());
        boolean tagged=com.simibubi.create.content.kinetics.fan.processing.FanProcessingType.getAt(h.getLevel(),h.absolutePos(pos))
            ==com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes.SMOKING;
        h.assertTrue(recipe==enabled,"Recipe does not respect loaded content config");
        h.assertTrue(tagged==enabled,"Catalyst tag does not respect loaded content config");
        System.out.println("CCD_CONTENT_SWITCH smoking="+enabled+" recipe="+recipe+" tag="+tagged);
        h.succeed();
    }
    @GameTest(template="empty") public static void fluidOriginCategoryControlsAllForms(GameTestHelper h) {
        var setting=CCDFeatures.CONTENT.get("base_fluids");boolean previous=setting.get();
        try {
            setting.set(false);setting.clearCache();
            for(String fluid:java.util.List.of("haunting","slime","smoking_fluid")) {
                h.assertTrue(!CCDFeatures.enabled(fluid)&&!CCDFeatures.enabled("flowing_"+fluid)
                    &&!CCDFeatures.enabled(fluid+"_bucket"),"Category did not disable all forms: "+fluid);
            }
            for(String fluid:java.util.List.of("seething_reagent","powder_snow","quicksand"))
                h.assertTrue(CCDFeatures.CONTENT.get(fluid).getDefault(),"Standalone fluid default changed");
            setting.set(true);setting.clearCache();
            h.assertTrue(CCDFeatures.enabled("haunting_bucket"),"Category did not re-enable bucket");
        }finally{setting.set(previous);setting.clearCache();}
        h.succeed();
    }
}
