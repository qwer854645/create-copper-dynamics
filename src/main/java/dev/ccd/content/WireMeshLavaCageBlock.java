package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import dev.ccd.CopperDynamics;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Same manual and pipe interactions as the sink, with a temporary casing shell. */
public final class WireMeshLavaCageBlock extends CopperWaterBasinBlock {
    public static final MapCodec<WireMeshLavaCageBlock> CODEC = simpleCodec(WireMeshLavaCageBlock::new);
    public WireMeshLavaCageBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getInteractionShape(net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }
    @Override public BlockEntityType<? extends CopperWaterBasinBlockEntity> getBlockEntityType() {
        return CopperDynamics.WIRE_MESH_LAVA_CAGE_BE.get();
    }
}
