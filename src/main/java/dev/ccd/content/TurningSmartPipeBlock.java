package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Two fixed perpendicular ports, with a full signed frame for the filter housing. */
public final class TurningSmartPipeBlock extends DirectionalBlock
    implements IBE<TurningSmartPipeBlockEntity>, IWrenchable, ProperWaterloggedBlock, TransformableBlock {
    public static final MapCodec<TurningSmartPipeBlock> CODEC = simpleCodec(TurningSmartPipeBlock::new);
    public static final IntegerProperty ROLL = IntegerProperty.create("roll", 0, 3);

    public TurningSmartPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ROLL, 0).setValue(WATERLOGGED, false));
    }
    @Override protected MapCodec<? extends DirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROLL, WATERLOGGED);
    }
    public static Direction side(BlockState state, Direction local) { return PumpOrientation.side(state, ROLL, local); }
    public static boolean open(BlockState state, Direction face) {
        return state.getBlock() instanceof TurningSmartPipeBlock
            && (face == side(state, Direction.NORTH) || face == side(state, Direction.WEST));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var preferred = PumpPlacement.preferredConnection(context);
        var selected = defaultBlockState();
        int best = Integer.MIN_VALUE;
        for (var facing : Direction.values()) for (int roll = 0; roll < 4; roll++) {
            var candidate = defaultBlockState().setValue(FACING, facing).setValue(ROLL, roll);
            if (preferred != null && !open(candidate, preferred)) continue;
            int score = 0;
            for (var port : Direction.values()) if (open(candidate, port) && PumpPlacement.connects(context, port)) score += 10;
            if (facing == context.getNearestLookingDirection().getOpposite()) score += 2;
            if (side(candidate, Direction.UP) == Direction.UP) score++;
            if (score > best) { best = score; selected = candidate; }
        }
        return withWater(selected, context);
    }
    @Override public BlockState getRotatedBlockState(BlockState state, Direction clicked) {
        return PumpOrientation.rotate(state, ROLL, clicked);
    }
    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return PumpOrientation.oriented(state, ROLL, rotation.rotate(state.getValue(FACING)), rotation.rotate(side(state, Direction.EAST)));
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return PumpOrientation.oriented(state, ROLL, mirror.mirror(state.getValue(FACING)), mirror.mirror(side(state, Direction.EAST)));
    }
    @Override public BlockState transform(BlockState state, StructureTransform transform) {
        return PumpOrientation.transform(state, ROLL, transform);
    }
    @Override public FluidState getFluidState(BlockState state) { return fluidState(state); }
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState next, LevelAccessor level, BlockPos pos, BlockPos neighbour) {
        updateWater(level, state, pos);
        return state;
    }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide() && !state.equals(old)) level.scheduleTick(pos, this, 1);
    }
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block other, BlockPos from, boolean moving) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 1);
    }
    @Override public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        ThreeWayValveBlock.refreshNetwork(level, pos);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide()) ThreeWayValveBlock.refreshNetwork(level, pos);
            IBE.onRemove(state, level, pos, next);
        }
        super.onRemove(state, level, pos, next, moving);
    }
    @Override public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
        net.minecraft.world.phys.shapes.CollisionContext context) {
        return TurningSmartPipeShapes.get(state);
    }
    @Override public Class<TurningSmartPipeBlockEntity> getBlockEntityClass() { return TurningSmartPipeBlockEntity.class; }
    @Override public BlockEntityType<? extends TurningSmartPipeBlockEntity> getBlockEntityType() { return CopperDynamics.TURNING_SMART_PIPE_BE.get(); }
}
