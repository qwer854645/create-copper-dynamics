package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.FluidAtomizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class AtomizerConsumptionTests {
    @GameTest(template="empty") public static void forcedCostsTakePrecedenceAndUnlistedFluidsKeepMultipliers(GameTestHelper h){
        var global=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;
        var multipliers=CCDConfig.ATOMIZER_FLUID_MULTIPLIERS;
        var overrides=CCDConfig.ATOMIZER_FLUID_OVERRIDES;
        double oldGlobal=global.get();var oldMultipliers=multipliers.get();var oldOverrides=overrides.get();
        try{
            global.set(0d);global.clearCache();
            multipliers.set(java.util.List.of("minecraft:water=100"));multipliers.clearCache();
            overrides.set(java.util.List.of("minecraft:water=3","minecraft:water=7","minecraft:lava=0"));overrides.clearCache();
            var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
            var lava=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1000);
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(4000,water)==7,"Override must beat global zero and use last entry");
            global.set(2d);global.clearCache();
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(1,water)==7,"Base cost or multipliers changed forced cost");
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(4000,lava)==0,"Zero override ignored");
            var slime=new net.neoforged.neoforge.fluids.FluidStack(CCDFluids.SLIME.get(),1);
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10,slime)==20,"Unlisted fluid did not retain normal cost");
        }finally{
            global.set(oldGlobal);global.clearCache();multipliers.set(oldMultipliers);multipliers.clearCache();
            overrides.set(oldOverrides);overrides.clearCache();
        }h.succeed();
    }
    @GameTest(template="empty") public static void forcedCostDrainsOncePerIntervalAndStillRequiresMedium(GameTestHelper h) throws Exception {
        var global=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;var overrides=CCDConfig.ATOMIZER_FLUID_OVERRIDES;
        double oldGlobal=global.get();var oldOverrides=overrides.get();
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        var prepare=FluidAtomizerBlockEntity.class.getDeclaredMethod("prepareMist");prepare.setAccessible(true);
        var paidUntil=FluidAtomizerBlockEntity.class.getDeclaredField("paidUntil");paidUntil.setAccessible(true);
        try{
            global.set(0d);global.clearCache();
            overrides.set(java.util.List.of("ccd:smoking_fluid=7"));overrides.clearCache();atomizer.setSpeed(32);
            prepare.invoke(atomizer);h.assertTrue(!atomizer.mistActive(),"Override enabled empty atomizer");
            var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
            var handler=atomizer.fluidHandler(null);
            handler.fill(new net.neoforged.neoforge.fluids.FluidStack(medium.source.get(),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            prepare.invoke(atomizer);
            h.assertTrue(atomizer.mistActive()&&handler.getFluidInTank(0).getAmount()==993,"Forced cost did not drain despite global zero");
            h.assertTrue(paidUntil.getLong(atomizer)==h.getLevel().getGameTime()+20,"Override changed native interval");
            prepare.invoke(atomizer);h.assertTrue(handler.getFluidInTank(0).getAmount()==993,"Consumed twice within paid interval");
            handler.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            prepare.invoke(atomizer);h.assertTrue(atomizer.mistActive(),"Removing stored fluid cancelled an already paid interval");
            paidUntil.setLong(atomizer,h.getLevel().getGameTime());
            prepare.invoke(atomizer);h.assertTrue(!atomizer.mistActive(),"Override started an unpaid interval with no medium");
            overrides.set(java.util.List.of("ccd:smoking_fluid=0"));overrides.clearCache();
            handler.fill(new net.neoforged.neoforge.fluids.FluidStack(medium.source.get(),1),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            prepare.invoke(atomizer);h.assertTrue(atomizer.mistActive()&&handler.getFluidInTank(0).getAmount()==1,"Zero override consumed required medium");
        }finally{global.set(oldGlobal);global.clearCache();overrides.set(oldOverrides);overrides.clearCache();}
        h.succeed();
    }
    @GameTest(template="empty") public static void lastForcedQuantumKeepsItsPaidInterval(GameTestHelper h) throws Exception {
        var global=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;var overrides=CCDConfig.ATOMIZER_FLUID_OVERRIDES;
        double oldGlobal=global.get();var oldOverrides=overrides.get();
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        var prepare=FluidAtomizerBlockEntity.class.getDeclaredMethod("prepareMist");prepare.setAccessible(true);
        var paidUntil=FluidAtomizerBlockEntity.class.getDeclaredField("paidUntil");paidUntil.setAccessible(true);
        try{
            global.set(0d);global.clearCache();
            overrides.set(java.util.List.of("ccd:smoking_fluid=7"));overrides.clearCache();
            var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
            var handler=atomizer.fluidHandler(null);atomizer.setSpeed(32);
            handler.fill(new net.neoforged.neoforge.fluids.FluidStack(medium.source.get(),7),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            prepare.invoke(atomizer);
            long deadline=paidUntil.getLong(atomizer);
            h.assertTrue(atomizer.mistActive()&&handler.getFluidInTank(0).isEmpty(),"Last quantum was not paid");
            prepare.invoke(atomizer);
            h.assertTrue(atomizer.mistActive()&&paidUntil.getLong(atomizer)==deadline,"Last paid quantum ended early");
            paidUntil.setLong(atomizer,h.getLevel().getGameTime());
            prepare.invoke(atomizer);
            h.assertTrue(!atomizer.mistActive(),"Empty tank started another paid interval");
        }finally{global.set(oldGlobal);global.clearCache();overrides.set(oldOverrides);overrides.clearCache();}
        h.succeed();
    }
    @GameTest(template="empty") public static void freeFluidOverridesAndMultipliersRequireMediumImmediately(GameTestHelper h) throws Exception {
        var global=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;var overrides=CCDConfig.ATOMIZER_FLUID_OVERRIDES;
        var multipliers=CCDConfig.ATOMIZER_FLUID_MULTIPLIERS;
        double oldGlobal=global.get();var oldOverrides=overrides.get();var oldMultipliers=multipliers.get();
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        var prepare=FluidAtomizerBlockEntity.class.getDeclaredMethod("prepareMist");prepare.setAccessible(true);
        try{
            global.set(1d);global.clearCache();atomizer.setSpeed(32);
            var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
            var handler=atomizer.fluidHandler(null);
            for(boolean forced:new boolean[]{true,false}){
                overrides.set(forced?java.util.List.of("ccd:smoking_fluid=0"):java.util.List.of());overrides.clearCache();
                multipliers.set(forced?java.util.List.of():java.util.List.of("ccd:smoking_fluid=0"));multipliers.clearCache();
                handler.fill(new net.neoforged.neoforge.fluids.FluidStack(medium.source.get(),1),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                prepare.invoke(atomizer);
                h.assertTrue(atomizer.mistActive()&&handler.getFluidInTank(0).getAmount()==1,"Free route consumed its medium");
                handler.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                prepare.invoke(atomizer);
                h.assertTrue(!atomizer.mistActive(),"Free mist continued after its medium was removed");
            }
        }finally{
            global.set(oldGlobal);global.clearCache();overrides.set(oldOverrides);overrides.clearCache();
            multipliers.set(oldMultipliers);multipliers.clearCache();
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void perFluidCostsMultiplyGlobalAndRoundOnce(GameTestHelper h){
        var global=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;var fluids=CCDConfig.ATOMIZER_FLUID_MULTIPLIERS;
        double oldGlobal=global.get();var oldFluids=fluids.get();
        try{
            global.set(2d);global.clearCache();fluids.set(java.util.List.of("minecraft:water=0.25","minecraft:lava=0"));fluids.clearCache();
            var water=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
            var lava=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA,1000);
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(3,water)==2,"Multipliers or rounding incorrect");
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10,lava)==0,"Per-fluid zero ignored");
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10,new net.neoforged.neoforge.fluids.FluidStack(CCDFluids.SLIME.get(),1))==20,"Unlisted fluid default changed");
            global.set(0d);global.clearCache();h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10,water)==0,"Global zero overridden");
        }finally{global.set(oldGlobal);global.clearCache();fluids.set(oldFluids);fluids.clearCache();}h.succeed();
    }
    @GameTest(template="empty") public static void zeroCostKeepsMediumAndStillNeedsFluid(GameTestHelper h) throws Exception {
        var setting=CCDConfig.ATOMIZER_CONSUMPTION_MULTIPLIER;
        double previous=setting.get();
        var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer=(FluidAtomizerBlockEntity)h.getBlockEntity(pos);
        var method=FluidAtomizerBlockEntity.class.getDeclaredMethod("prepareMist");method.setAccessible(true);
        try {
            setting.set(0d);setting.clearCache();atomizer.setSpeed(32);
            method.invoke(atomizer);
            h.assertTrue(!atomizer.mistActive(),"Empty atomizer produced free effects");
            var medium=dev.ccd.compat.ProcessingMedia.ALL.stream().filter(m->m.id.equals("smoking_fluid")).findFirst().orElseThrow();
            var handler=atomizer.fluidHandler(null);
            handler.fill(new net.neoforged.neoforge.fluids.FluidStack(medium.source.get(),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            method.invoke(atomizer);
            h.assertTrue(atomizer.mistActive()&&atomizer.activeFluid().getFluid()==medium.source.get(),"Zero cost lost processing medium");
            h.assertTrue(handler.getFluidInTank(0).getAmount()==1000,"Zero cost consumed fluid");
            handler.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            method.invoke(atomizer);
            h.assertTrue(!atomizer.mistActive(),"Zero cost continued after removing medium");
            setting.set(1d);setting.clearCache();
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10)==10,"Unit multiplier changed base cost");
            setting.set(.25d);setting.clearCache();
            h.assertTrue(FluidAtomizerBlockEntity.consumptionAmount(10)==3,"Fractional cost did not round up");
        } finally {setting.set(previous);setting.clearCache();}
        h.assertTrue(setting.getDefault()==0d,"Consumption must default to zero");h.succeed();
    }
}
