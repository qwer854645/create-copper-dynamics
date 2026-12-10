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
        var filter = new FilteringBehaviour(this, new ValueBoxTransform() {
            @Override public Vec3 getLocalOffset(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
                // Outer filter face at z=4.15, not the covered inner housing face at z=7.15.
                // Rotate its centre about the model's [8,12,13] pivot by 45 degrees.
                double y = (12 + (8.5 - 12 + 8.85) / Math.sqrt(2)) / 16;
                double z = (13 + (8.5 - 12 - 8.85) / Math.sqrt(2)) / 16;
                var up = Vec3.atLowerCornerOf(TurningSmartPipeBlock.side(state, Direction.UP).getNormal());
                var south = Vec3.atLowerCornerOf(TurningSmartPipeBlock.side(state, Direction.SOUTH).getNormal());
                return new Vec3(.5, .5, .5).add(up.scale(y - .5)).add(south.scale(z - .5))
                    // Native ValueBoxRenderer moves flat items inward by 0.15 * 0.515625 * 0.5
                    // blocks. Clear that offset and the item's thickness so its front stays visible.
                    .add(up.subtract(south).normalize().scale(1 / 16d));
            }
            @Override public void rotate(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state,
                com.mojang.blaze3d.vertex.PoseStack pose) {
                var right = TurningSmartPipeBlock.side(state, Direction.EAST);
                var up = TurningSmartPipeBlock.side(state, Direction.UP);
                var south = TurningSmartPipeBlock.side(state, Direction.SOUTH);
                var frame = new org.joml.Matrix3f().setColumn(0, new org.joml.Vector3f(right.getStepX(), right.getStepY(), right.getStepZ()))
                    .setColumn(1, new org.joml.Vector3f(up.getStepX(), up.getStepY(), up.getStepZ()))
                    .setColumn(2, new org.joml.Vector3f(south.getStepX(), south.getStepY(), south.getStepZ()));
                pose.mulPose(new org.joml.Quaternionf().setFromNormalized(frame));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(45));
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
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
