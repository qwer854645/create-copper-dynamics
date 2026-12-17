package dev.ccd.content;

import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import dev.ccd.CopperDynamics;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Native smart-pipe persistence and filter UI, with an elbow instead of an axial transport. */
public final class TurningSmartPipeBlockEntity extends SmartFluidPipeBlockEntity {
    public TurningSmartPipeBlockEntity(BlockPos pos, BlockState state) { super(CopperDynamics.TURNING_SMART_PIPE_BE.get(), pos, state); }
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // The native axial behaviour and its mounting transform assume FACE and horizontal FACING.
        var filter = new FilteringBehaviour(this, new ValueBoxTransform.Sided() {
            @Override protected Vec3 getSouthLocation() { return new Vec3(.5, .5, 14.5 / 16d); }
            @Override protected boolean isSideActive(BlockState state, Direction face) {
                return face == TurningSmartPipeBlock.side(state, Direction.UP)
                    || face == TurningSmartPipeBlock.side(state, Direction.DOWN);
            }
            @Override public Vec3 getLocalOffset(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
                if (!isSideActive(state, getSide())) return null;
                var up = Vec3.atLowerCornerOf(TurningSmartPipeBlock.side(state, Direction.UP).getNormal());
                double height = getSide() == TurningSmartPipeBlock.side(state, Direction.UP) ? 14.5 : 1.5;
                return new Vec3(.5, .5, .5).add(up.scale(height / 16d - .5));
            }
            @Override public float getScale() { return super.getScale() * 1.02f; }
            @Override public void rotate(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state,
                com.mojang.blaze3d.vertex.PoseStack pose) {
                var right = TurningSmartPipeBlock.side(state, Direction.EAST);
                var up = TurningSmartPipeBlock.side(state, Direction.UP);
                var south = TurningSmartPipeBlock.side(state, Direction.SOUTH);
                var frame = new org.joml.Matrix3f().setColumn(0, new org.joml.Vector3f(right.getStepX(), right.getStepY(), right.getStepZ()))
                    .setColumn(1, new org.joml.Vector3f(up.getStepX(), up.getStepY(), up.getStepZ()))
                    .setColumn(2, new org.joml.Vector3f(south.getStepX(), south.getStepY(), south.getStepZ()));
                pose.mulPose(new org.joml.Quaternionf().setFromNormalized(frame));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(
                    getSide() == TurningSmartPipeBlock.side(state, Direction.UP) ? 270 : 90));
            }
        }).forFluids().withCallback(stack -> {
            if (level != null && !level.isClientSide()) level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        });
        behaviours.add(filter);
        behaviours.add(new FluidTransportBehaviour(this) {
            @Override public boolean canHaveFlowToward(BlockState state, Direction face) {
                return dev.ccd.CCDFeatures.enabled(state) && TurningSmartPipeBlock.open(state, face);
            }
            @Override public boolean canPullFluidFrom(FluidStack fluid, BlockState state, Direction face) {
                return filter.test(fluid) && canHaveFlowToward(state, face) && super.canPullFluidFrom(fluid, state, face);
            }
        });
        registerAwardables(behaviours, com.simibubi.create.content.fluids.FluidPropagator.getSharedTriggers());
    }
    @Override public void clearContent() {
        var filter = getBehaviour(FilteringBehaviour.TYPE);
        if (filter != null) filter.setFilter(net.minecraft.world.item.ItemStack.EMPTY);
    }
}
