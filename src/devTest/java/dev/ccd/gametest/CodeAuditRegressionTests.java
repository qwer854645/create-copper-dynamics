package dev.ccd.gametest;

import java.util.List;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import dev.ccd.CCDFeatures;
import dev.ccd.CopperDynamics;
import dev.ccd.atomizing.AtomizerProcessing;
import dev.ccd.atomizing.AtomizingRecipe;
import dev.ccd.atomizing.AtomizingRules;
import dev.ccd.content.CopperBucketItem;
import dev.ccd.content.CopperWaterBasinBlockEntity;
import dev.ccd.content.FluidAtomizerBlockEntity;
import dev.ccd.content.PowderSnowPickupHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public final class CodeAuditRegressionTests {
    @GameTest(template="empty")
    public static void portableTanksRequireSneakingToDiscardAtFixedSources(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        for (var block : List.of(CopperDynamics.COPPER_WATER_BASIN.get(),
            CopperDynamics.COPPER_WATER_SUPPLY.get(), CopperDynamics.WIRE_MESH_LAVA_CAGE.get())) {
            h.setBlock(pos, block);
            var source = (CopperWaterBasinBlockEntity) h.getBlockEntity(pos);
            var supplied = source.getTankInventory().getFluid().copy();
            var other = supplied.getFluid().isSame(Fluids.WATER) ? Fluids.LAVA : Fluids.WATER;
            for (var item : List.of(CopperDynamics.COPPER_BUCKET.get(), CopperDynamics.BRASS_BUCKET.get())) {
                var held = new ItemStack(item);
                held.getCapability(Capabilities.FluidHandler.ITEM).fill(new FluidStack(other, 1000), FluidAction.EXECUTE);
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                player.setShiftKeyDown(false);
                item.onItemUseFirst(held, new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                h.assertTrue(FluidStack.matches(CopperBucketItem.contents(player.getMainHandItem()), new FluidStack(other, 1000)),
                    "Ordinary source interaction discarded existing portable fluid");
                player.setShiftKeyDown(true);
                item.onItemUseFirst(player.getMainHandItem(), new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).isEmpty(), "Sneaking did not discard fluid");
                item.onItemUseFirst(player.getMainHandItem(), new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                h.assertTrue(CopperBucketItem.contents(player.getMainHandItem()).isEmpty(), "Disposal gesture filled an empty tank");
                player.setShiftKeyDown(false);
                item.onItemUseFirst(player.getMainHandItem(), new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                var filled = CopperBucketItem.contents(player.getMainHandItem());
                h.assertTrue(FluidStack.isSameFluidSameComponents(filled, supplied)
                    && filled.getAmount() == (item == CopperDynamics.BRASS_BUCKET.get() ? 8000 : 4000),
                    "Ordinary interaction failed to fill the portable tank from the source");
                h.assertTrue(FluidStack.matches(source.getTankInventory().getFluid(), supplied), "Fixed source fluid changed");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void customEntityDurationSurvivesOtherFanAndClearedNativeProgress(GameTestHelper h) throws Exception {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CopperDynamics.FLUID_ATOMIZER.get());
        var atomizer = (FluidAtomizerBlockEntity) h.getBlockEntity(pos);
        var recipe = new AtomizingRecipe(FluidIngredient.of(Fluids.WATER), "",
            new AtomizingRecipe.Consumption(10, 20), 0, 0,
            List.of(new AtomizingRecipe.ItemRule(Ingredient.of(Items.BEEF),
                List.of(new AtomizingRecipe.Output(new ItemStack(Items.DIAMOND), 1)), 37, "")),
            List.of(), 0, List.of(), "", 20, true);
        var type = CopperDynamics.ATOMIZING_FAN_TYPE.get();
        set(atomizer, "active", new AtomizingRules.Selection("ccd:audit_timer", recipe, type, 10, 20, false));
        set(atomizer, "activeFluid", new FluidStack(Fluids.WATER, 10));
        set(atomizer, "mistActive", true);
        for (boolean clearProgress : new boolean[] {false, true}) {
            var absolute = h.absolutePos(pos);
            var entity = new ItemEntity(h.getLevel(), absolute.getX(), absolute.getY(), absolute.getZ(), new ItemStack(Items.BEEF));
            AtomizerProcessing.withSource(atomizer, () -> {
                for (int tick = 0; tick < 5; tick++) {
                    h.assertTrue(FanProcessing.canProcess(entity, type), "Custom input was rejected");
                    FanProcessing.applyProcessing(entity, type);
                }
            });
            if (clearProgress) entity.getPersistentData().remove("CreateData");
            else {
                h.assertTrue(FanProcessing.canProcess(entity, AllFanProcessingTypes.SMOKING), "Native fan fixture cannot smoke beef");
                FanProcessing.applyProcessing(entity, AllFanProcessingTypes.SMOKING);
            }
            AtomizerProcessing.withSource(atomizer, () -> {
                for (int tick = 1; tick <= 19; tick++) {
                    h.assertTrue(FanProcessing.canProcess(entity, type), "Custom processing did not resume");
                    boolean converted = FanProcessing.applyProcessing(entity, type);
                    h.assertTrue(converted == (tick == 19), "Doubled custom speed changed after native progress replacement: " + tick);
                }
            });
            h.assertTrue(entity.getItem().is(Items.DIAMOND), "Custom processing produced the wrong output");
        }
        h.succeed();
    }

    private static void set(FluidAtomizerBlockEntity owner, String name, Object value) throws Exception {
        var field = FluidAtomizerBlockEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }

    @GameTest(template="empty")
    public static void disablingPowderSnowStopsRetainedWorldPickupHandlers(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, Blocks.POWDER_SNOW);
        var handler = new PowderSnowPickupHandler(h.getLevel(), h.absolutePos(pos));
        var setting = CCDFeatures.CONTENT.get("powder_snow");
        boolean previous = setting.get();
        try {
            setting.set(false);
            setting.clearCache();
            for (var action : FluidAction.values()) {
                h.assertTrue(handler.getFluidInTank(0).isEmpty() && handler.drain(1000, action).isEmpty(),
                    "Disabled CCD snow support still extracted world snow");
                h.assertTrue(h.getBlockState(pos).is(Blocks.POWDER_SNOW), "Disabled extraction removed vanilla snow");
            }
            setting.set(true);
            setting.clearCache();
            h.assertTrue(handler.drain(1000, FluidAction.EXECUTE).getAmount() == 1000 && h.getBlockState(pos).isAir(),
                "Re-enabling snow support did not restore extraction");
        } finally {
            setting.set(previous);
            setting.clearCache();
        }
        h.succeed();
    }
}
