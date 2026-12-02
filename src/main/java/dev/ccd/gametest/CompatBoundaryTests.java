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
