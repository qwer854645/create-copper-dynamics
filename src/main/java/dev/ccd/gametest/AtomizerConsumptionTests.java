package dev.ccd.gametest;

import dev.ccd.*;
import dev.ccd.content.FluidAtomizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class AtomizerConsumptionTests {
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
