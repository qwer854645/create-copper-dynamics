package dev.ccd.gametest;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import dev.ccd.CopperDynamics;
import dev.ccd.content.FluidAccessBlock;
import dev.ccd.content.FluidAccessBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CopperDynamics.ID)
@PrefixGameTestTemplate(false)
public final class FluidBridgeTransformTests {
    @GameTest(template = "empty")
    public static void wrenchKeepsFiltersOnTheirPhysicalEnds(GameTestHelper h) {
        var pos = new BlockPos(3, 3, 3);
        Direction[][] paths = {
            {Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST},
            {Direction.NORTH, Direction.DOWN, Direction.SOUTH, Direction.UP, Direction.NORTH}
        };
        for (int i = 0; i < paths.length; i++) {
            h.setBlock(pos, Blocks.AIR);
            fixture(h, pos, paths[i][0]);
            for (int turn = 1; turn < paths[i].length; turn++) {
                wrench(h, pos, i == 0 ? Direction.UP : Direction.WEST);
                assertFilters(h, pos, paths[i][turn]);
            }
        }
        // Clicking a connected end uses the block's alternate wrench axis.
        h.setBlock(pos, Blocks.AIR);
        fixture(h, pos, Direction.WEST);
        wrench(h, pos, Direction.WEST);
        assertFilters(h, pos, Direction.NORTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nativeContraptionRoundTripRotatesAndMirrorsBothFilters(GameTestHelper h) {
        var pos = new BlockPos(3, 3, 3);
        var absolute = h.absolutePos(pos);
        try {
            for (var axis : Direction.Axis.values()) {
                for (var mirror : Mirror.values()) {
                    Direction original = axis == Direction.Axis.X ? Direction.NORTH : Direction.WEST;
                    h.setBlock(pos, Blocks.AIR);
                    fixture(h, pos, original);
                    var contraption = new BearingContraption(false, Direction.UP);
                    h.assertTrue(contraption.assemble(h.getLevel(), absolute.below()), "Bridge capture failed");
                    contraption.getStorage().initialize();
                    contraption.removeBlocksFromWorld(h.getLevel(), BlockPos.ZERO);
                    var restored = Contraption.fromNBT(h.getLevel(),
                        contraption.writeNBT(h.getLevel().registryAccess(), false), false);
                    var transform = new StructureTransform(absolute, axis, Rotation.CLOCKWISE_90, mirror);
                    restored.addBlocksToWorld(h.getLevel(), transform);
                    assertFilters(h, pos, transform.rotateFacing(transform.mirrorFacing(original)));
                    // Normal initialization must not replay the original, untransformed data.
                    ((FluidAccessBlockEntity) h.getBlockEntity(pos)).initialize();
                    assertFilters(h, pos, transform.rotateFacing(transform.mirrorFacing(original)));
                }
            }
            h.succeed();
        } catch (AssemblyException error) {
            throw new RuntimeException(error);
        }
    }

    @GameTest(template = "empty")
    public static void wrenchTransfersRealFilterWithoutRefundingAnExtraItem(GameTestHelper h) {
        var pos = new BlockPos(3, 3, 3);
        fixture(h, pos, Direction.WEST);
        var access = (FluidAccessBlockEntity) h.getBlockEntity(pos);
        var filter = new ItemStack(CopperDynamics.FLUID_FILTER.get());
        filter.set(DataComponents.CUSTOM_NAME, Component.literal("Bridge rotation ownership"));
        access.filters.setFilter(Direction.WEST, filter);
        filter = access.filters.getFilter(Direction.WEST).copy();
        wrench(h, pos, Direction.UP);
        h.assertTrue(ItemStack.isSameItemSameComponents(access.filters.getFilter(Direction.NORTH), filter),
            "Real filter or its components were lost during wrench rotation");
        var installed = filter;
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(pos)).inflate(2))
            .stream().noneMatch(entity -> ItemStack.isSameItemSameComponents(entity.getItem(), installed)),
            "Rotating the bridge refunded a filter that is still installed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void filterPacketRebuildsSlotsForChangedAxis(GameTestHelper h) {
        var pos = new BlockPos(3, 3, 3);
        fixture(h, pos, Direction.WEST);
        var access = (FluidAccessBlockEntity) h.getBlockEntity(pos);
        var packet = access.writeClient(new CompoundTag(), h.getLevel().registryAccess());
        var entries = packet.getList("Filters", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i);
            Direction side = Direction.from3DDataValue(entry.getInt("Side"));
            entry.putInt("Side", side == Direction.WEST ? Direction.NORTH.get3DDataValue() : Direction.SOUTH.get3DDataValue());
        }
        h.setBlock(pos, h.getBlockState(pos).setValue(FluidAccessBlock.FACING, Direction.NORTH));
        access.readClient(packet, h.getLevel().registryAccess());
        assertFilters(h, pos, Direction.NORTH);
        h.succeed();
    }

    private static void fixture(GameTestHelper h, BlockPos pos, Direction first) {
        h.setBlock(pos, CopperDynamics.FLUID_BRIDGE.get().defaultBlockState().setValue(FluidAccessBlock.FACING, first));
        var filters = ((FluidAccessBlockEntity) h.getBlockEntity(pos)).filters;
        filters.setFilter(first, new ItemStack(Items.WATER_BUCKET));
        filters.setFilter(first.getOpposite(), new ItemStack(Items.LAVA_BUCKET));
        filters.get(first).count = 7;
        filters.get(first).upTo = false;
    }

    private static void wrench(GameTestHelper h, BlockPos pos, Direction face) {
        var absolute = h.absolutePos(pos);
        var player = h.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
        CopperDynamics.FLUID_BRIDGE.get().onWrenched(h.getBlockState(pos),
            new UseOnContext(h.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit));
    }

    private static void assertFilters(GameTestHelper h, BlockPos pos, Direction first) {
        var access = (FluidAccessBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(h.getBlockState(pos).getValue(FluidAccessBlock.FACING).getAxis() == first.getAxis(), "Wrong bridge axis");
        for (var side : Direction.values()) {
            var filter = access.filters.get(side);
            if (side.getAxis() != first.getAxis()) {
                h.assertTrue(filter == null, "Filter remained on an inaccessible face");
            } else {
                h.assertTrue(filter != null && filter.getFilter().is(side == first ? Items.WATER_BUCKET : Items.LAVA_BUCKET),
                    "Filter lost or swapped at " + side);
                if (side == first) h.assertTrue(filter.count == 7 && !filter.upTo, "Native filter settings were lost");
            }
        }
    }
}
