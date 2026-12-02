package dev.ccd.gametest;

import java.util.List;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.ccd.CopperDynamics;
import dev.ccd.atomizing.AtomizerProcessing;
import dev.ccd.atomizing.AtomizingRecipe;
import dev.ccd.atomizing.AtomizingRules;
import dev.ccd.content.FluidAtomizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class AtomizerSpeedTests {
    @GameTest(template="empty")
    public static void nativeEntityAndTransportedProcessingAreFasterOnlyInsideAtomizer(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CopperDynamics.FLUID_ATOMIZER.get());
        var owner = (FluidAtomizerBlockEntity) h.getBlockEntity(pos);
        var type = AllFanProcessingTypes.SMOKING;
        for (int count : new int[] {1, 16, 17, 64}) {
            for (boolean transported : new boolean[] {false, true}) {
                int normal = ticks(h, null, type, new ItemStack(Items.BEEF, count), transported, Items.COOKED_BEEF);
                int accelerated = ticks(h, owner, type, new ItemStack(Items.BEEF, count), transported, Items.COOKED_BEEF);
                // Transported processing retains its separate native initialization call.
                int expected = transported ? 1 + normal / 2 : (normal + 1) / 2;
                h.assertTrue(accelerated == expected, "Wrong atomizer duration for count=" + count + ", transported=" + transported);
                h.assertTrue(ticks(h, null, type, new ItemStack(Items.BEEF, count), transported, Items.COOKED_BEEF) == normal,
                    "Atomizer acceleration leaked into ordinary fan processing");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void customTransportedTimersHandleOddAndEvenDurations(GameTestHelper h) throws Exception {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CopperDynamics.FLUID_ATOMIZER.get());
        var owner = (FluidAtomizerBlockEntity) h.getBlockEntity(pos);
        var type = CopperDynamics.ATOMIZING_FAN_TYPE.get();
        for (int duration : new int[] {1, 2, 37, 38}) {
            var recipe = new AtomizingRecipe(FluidIngredient.of(Fluids.WATER), "",
                new AtomizingRecipe.Consumption(10, 20), 0, 0,
                List.of(new AtomizingRecipe.ItemRule(Ingredient.of(Items.BEEF),
                    List.of(new AtomizingRecipe.Output(new ItemStack(Items.DIAMOND), 1)), duration, "")),
                List.of(), 0, List.of(), "", 20, true);
            set(owner, "active", new AtomizingRules.Selection("ccd:speed_test", recipe, type, 10, 20, false));
            set(owner, "activeFluid", new FluidStack(Fluids.WATER, 10));
            set(owner, "mistActive", true);
            h.assertTrue(ticks(h, owner, type, new ItemStack(Items.BEEF), true, Items.DIAMOND) == (duration + 2) / 2,
                "Custom transported processing skipped or delayed completion: " + duration);
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void unprocessableTransportedItemsKeepNativeSentinel(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CopperDynamics.FLUID_ATOMIZER.get());
        var owner = (FluidAtomizerBlockEntity) h.getBlockEntity(pos);
        var item = new TransportedItemStack(new ItemStack(Items.DIRT));
        AtomizerProcessing.withSource(owner, () -> {
            for (int i = 0; i < 20; i++) {
                var result = FanProcessing.applyProcessing(item, h.getLevel(), AllFanProcessingTypes.SMOKING);
                h.assertTrue(result.doesNothing() && item.processingTime == -1 && item.stack.is(Items.DIRT),
                    "Acceleration changed an unprocessable item or its sentinel");
            }
        });
        h.succeed();
    }

    private static int ticks(GameTestHelper h, FluidAtomizerBlockEntity owner, FanProcessingType type,
        ItemStack input, boolean transported, net.minecraft.world.item.Item expected) {
        var entity = new ItemEntity(h.getLevel(), 0, 0, 0, input.copy());
        var item = new TransportedItemStack(input.copy());
        for (int tick = 1; tick <= 5000; tick++) {
            boolean[] converted = {false};
            Runnable step = () -> {
                if (transported) {
                    var result = FanProcessing.applyProcessing(item, h.getLevel(), type);
                    converted[0] = !result.doesNothing();
                    if (converted[0]) h.assertTrue(result.getOutputs().stream().allMatch(out -> out.stack.is(expected))
                        && result.getOutputs().stream().mapToInt(out -> out.stack.getCount()).sum() == input.getCount(),
                        "Acceleration changed the transported outputs");
                } else {
                    h.assertTrue(FanProcessing.canProcess(entity, type), "Entity fixture cannot be processed");
                    converted[0] = FanProcessing.applyProcessing(entity, type);
                    if (converted[0]) h.assertTrue(entity.getItem().is(expected) && entity.getItem().getCount() == input.getCount(),
                        "Acceleration changed the entity output");
                }
            };
            if (owner == null) step.run();
            else AtomizerProcessing.withSource(owner, step);
            if (converted[0]) return tick;
        }
        throw new AssertionError("Processing never completed");
    }

    private static void set(FluidAtomizerBlockEntity owner, String name, Object value) throws Exception {
        var field = FluidAtomizerBlockEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }
}
