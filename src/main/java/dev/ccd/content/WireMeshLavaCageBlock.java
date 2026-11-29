package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import dev.ccd.CopperDynamics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Same source interaction as the sink, with a shape matching the imported cage model. */
public final class WireMeshLavaCageBlock extends CopperWaterBasinBlock {
    public static final MapCodec<WireMeshLavaCageBlock> CODEC = simpleCodec(WireMeshLavaCageBlock::new);
    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
        Block.box(1, 0, 1, 15, 1, 15),
        Block.box(0, 1, 0, 16, 9, 16),
        Block.box(0, 9, 0, 16, 16, 2),
        Block.box(0, 9, 14, 16, 16, 16),
        Block.box(0, 9, 2, 2, 16, 14),
        Block.box(14, 9, 2, 16, 16, 14),
        // The model's center cover is a plane at y=15. Give it a thin solid
        // underside so collision and ray tests retain that exact upper surface.
        Block.box(2, 14.9375, 2, 14, 15, 14)).optimize();
    public WireMeshLavaCageBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPE;
    }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPE;
    }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getInteractionShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return SHAPE;
    }
    @Override public BlockEntityType<? extends CopperWaterBasinBlockEntity> getBlockEntityType() {
        return CopperDynamics.WIRE_MESH_LAVA_CAGE_BE.get();
    }
}
