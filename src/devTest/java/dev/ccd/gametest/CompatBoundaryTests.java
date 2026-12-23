package dev.ccd.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import dev.ccd.CCDFeatures;
import dev.ccd.CCDFluids;
import dev.ccd.CopperDynamics;
import dev.ccd.compat.FanCompat;
import dev.ccd.compat.SableAirflow;
import dev.ccd.compat.pnp.PnPCompat;
import dev.ccd.content.CreativeDeliveryTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class CompatBoundaryTests {
    @GameTest(template="empty") @SuppressWarnings("unchecked")
    public static void liquidFuelAdapterRejectsBatchesTheReservoirCannotBurn(GameTestHelper h) {
        if(!net.neoforged.fml.ModList.get().isLoaded("createliquidfuel")){h.succeed();return;}
        var fluid=CCDFluids.QUICKSAND.get();
        var stack=new FluidStack(fluid,1000);
        try {
            var api=Class.forName("com.forsteri.createliquidfuel.core.LiquidFuels");
            var dataMap=(net.neoforged.neoforge.registries.datamaps.DataMapType<net.minecraft.world.level.material.Fluid,Object>)
                api.getField("DATA_MAP").get(null);
            // A user datapack may already override the legacy fixture's medium.
            if(fluid.builtInRegistryHolder().getData(dataMap)!=null){h.succeed();return;}
            var field=Class.forName("com.forsteri.createliquidfuel.core.BurnerStomachHandler").getField("LIQUID_BURNER_FUEL_MAP");
            var original=(java.util.Map<net.minecraft.world.level.material.Fluid,Object>)field.get(null);
            var fixture=new java.util.HashMap<>(original);
            var triplet=Class.forName("com.forsteri.createliquidfuel.util.Triplet").getConstructor(Object.class,Object.class,Object.class);
            var pos=new BlockPos(2,2,2);h.setBlock(pos,CopperDynamics.TANK_BURNER.get());
            var burner=(dev.ccd.content.TankBlazeBurnerBlockEntity)h.getBlockEntity(pos);
            var port=burner.openFluidHandler();
            field.set(null,fixture);
            try {
                for(var values:new int[][]{{20,4001},{10001,10},{-1,10},{20,-1}}){
                    fixture.put(fluid,com.mojang.datafixers.util.Pair.of(net.minecraft.resources.ResourceLocation.parse("ccd:boundary_fuel"),
                        triplet.newInstance(values[0],false,values[1])));
                    h.assertTrue(dev.ccd.compat.LiquidFuelCompat.find(fluid)==null,"Unsupported external fuel batch was advertised as usable");
                    h.assertTrue(!port.isFluidValid(0,stack)&&port.fill(stack.copy(),
                        net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==0,
                        "Reservoir accepted fuel whose batch it could never burn");
                }
                fixture.put(fluid,com.mojang.datafixers.util.Pair.of(net.minecraft.resources.ResourceLocation.parse("ccd:boundary_fuel"),
                    triplet.newInstance(20,false,10)));
                h.assertTrue(port.fill(stack,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==1000,
                    "One unsupported definition disabled subsequent valid external fuel");
                burner.tick();
                h.assertTrue(burner.tank.getFluidAmount()==990&&burner.getRemainingBurnTime()==20,
                    "Valid external fuel changed its energy ratio");
            } finally {field.set(null,original);}
        } catch(ReflectiveOperationException error){throw new RuntimeException(error);}
        h.succeed();
    }
    @GameTest(template="empty")
    public static void nativeBurnerValidityHonorsDisabledFluidSwitch(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
            com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
            com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SMOULDERING));
        var burner=(com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity)h.getBlockEntity(pos);
        var port=new dev.ccd.compat.SuperLavaFuel(burner);
        var fluid=new FluidStack(dev.ccd.compat.ProcessingMedia.ALL.getFirst().source.get(),1000);
        var setting=CCDFeatures.CONTENT.get("seething_reagent");
        boolean previous=setting.get();
        try {
            setting.set(false);setting.clearCache();
            h.assertTrue(!port.isFluidValid(0,fluid),"Disabled medium was advertised as valid native burner fuel");
            for(var action:net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.values())
                h.assertTrue(port.fill(fluid.copy(),action)==0,"Disabled native burner fuel was accepted");
            setting.set(true);setting.clearCache();
            h.assertTrue(port.isFluidValid(0,fluid)&&port.fill(fluid,
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)==1000,
                "Re-enabled native burner fuel stayed unavailable");
            h.assertTrue(port.getFluidInTank(0).isEmpty()&&burner.getRemainingBurnTime()==0,
                "Validity or simulation changed native fuel state");
        } finally {setting.set(previous);setting.clearCache();}
        h.succeed();
    }
    @GameTest(template="empty")
    public static void disabledMediumCannotCreateAnExternalCatalyst(GameTestHelper h) {
        var setting = CCDFeatures.CONTENT.get("quicksand");
        boolean previous = setting.get();
        var fluid = new FluidStack(CCDFluids.QUICKSAND.get(), 1000);
        try {
            setting.set(false);
            setting.clearCache();
            h.assertTrue(FanCompat.catalyst(fluid) == null, "Disabled CCD medium produced a Connected catalyst");
            setting.set(true);
            setting.clearCache();
            h.assertTrue("fan_sanding_catalyst".equals(FanCompat.catalyst(fluid)), "Re-enabled medium lost catalyst conversion");
            h.assertTrue(FanCompat.catalyst(FluidStack.EMPTY) == null, "Empty medium produced a catalyst");
        } finally {
            setting.set(previous);
            setting.clearCache();
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void inactiveCreativeRelayDoesNotRestrictOtherNetworkSources(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CopperDynamics.CREATIVE_DELIVERY_TANK.get());
        var relay = (CreativeDeliveryTankBlockEntity) h.getBlockEntity(pos);
        var setting = CCDFeatures.CONTENT.get("creative_delivery_fluid_tank");
        boolean previous = setting.get();
        try {
            setting.set(true);
            setting.clearCache();
            h.assertTrue(!PnPCompat.restrictsWorldOutput(relay), "Empty relay restricted another source");
            relay.select(new FluidStack(Fluids.WATER, 1000));
            h.assertTrue(PnPCompat.restrictsWorldOutput(relay), "Active container-only relay allowed world output");
            relay.worldOutput.setValue(1);
            h.assertTrue(!PnPCompat.restrictsWorldOutput(relay), "World-output mode still restricted the network");
            relay.worldOutput.setValue(0);
            setting.set(false);
            setting.clearCache();
            h.assertTrue(!PnPCompat.restrictsWorldOutput(relay), "Disabled relay restricted another source");
            h.assertTrue(!PnPCompat.restrictsWorldOutput(null), "Missing relay restricted the network");
        } finally {
            setting.set(previous);
            setting.clearCache();
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void mainWorldAirflowKeepsEntityPositionAndBounds(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, AllBlocks.ENCASED_FAN.get());
        var fan = (EncasedFanBlockEntity) h.getBlockEntity(pos);
        var current = fan.getAirCurrent();
        current.tick();
        var entity = h.spawn(EntityType.PIG, pos.east());
        h.assertTrue(SableAirflow.bounds(current, entity).equals(entity.getBoundingBox()), "Main-world bounds were transformed");
        h.assertTrue(SableAirflow.position(current, entity).equals(entity.position()), "Main-world position was transformed");
        h.succeed();
    }

    @GameTest(template="empty", timeoutTicks=40)
    public static void tankFuelAdaptersCannotBurnDisabledMedia(GameTestHelper h) {
        // Exercise the native bucket fallback's actual work tick as well as the
        // per-tick Liquid Fuel / CCA paths, without holding a global switch off.
        int delay = 1 + (int) Math.floorMod(9 - h.getLevel().getGameTime(), 10);
        h.runAfterDelay(delay, () -> {
            var setting = CCDFeatures.CONTENT.get("seething_reagent");
            boolean previous = setting.get();
            var pos = new BlockPos(2, 2, 2);
            h.setBlock(pos, CopperDynamics.TANK_BURNER.get());
            var burner = (dev.ccd.content.TankBlazeBurnerBlockEntity) h.getBlockEntity(pos);
            var fluid = new FluidStack(dev.ccd.compat.ProcessingMedia.ALL.getFirst().source.get(), 1000);
            try {
                setting.set(false);
                setting.clearCache();
                var port = burner.openFluidHandler();
                for (var action : net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.values())
                    h.assertTrue(!port.isFluidValid(0, fluid) && port.fill(fluid.copy(), action) == 0,
                        "Disabled medium was accepted through a liquid fuel adapter");
                burner.tank.setFluid(fluid.copy()); // Existing saved cargo bypasses insertion validation.
                burner.tick();
                h.assertTrue(burner.tank.getFluidAmount() == 1000 && burner.getRemainingBurnTime() == 0,
                    "Liquid fuel adapter consumed disabled saved media");
                h.assertTrue(FluidStack.matches(port.drain(1000,
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE), fluid),
                    "Disabled saved fluid could not be recovered");
            } finally {
                setting.set(previous);
                setting.clearCache();
            }
            h.succeed();
        });
    }
}
