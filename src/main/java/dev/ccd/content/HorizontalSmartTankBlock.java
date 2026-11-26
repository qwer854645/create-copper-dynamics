package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import dev.ccd.CopperDynamics;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class HorizontalSmartTankBlock extends SmartFluidTankBlock {
    public static final EnumProperty<Direction.Axis> AXIS=BlockStateProperties.HORIZONTAL_AXIS;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty NEGATIVE_END=BOTTOM;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty POSITIVE_END=TOP;
    public static final EnumProperty<HorizontalTankWindows.Panel> PANEL=EnumProperty.create("panel",HorizontalTankWindows.Panel.class);
    public static final MapCodec<HorizontalSmartTankBlock> CODEC=simpleCodec(HorizontalSmartTankBlock::new);
    public HorizontalSmartTankBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(AXIS,Direction.Axis.X).setValue(NEGATIVE_END,true).setValue(POSITIVE_END,true).setValue(PANEL,HorizontalTankWindows.Panel.WIDE_SINGLE)); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { super.createBlockStateDefinition(builder); builder.add(AXIS,PANEL); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(AXIS,context.getHorizontalDirection().getAxis()); }
    private BlockState transformed(BlockState state,Direction positive){
        var result=state.setValue(AXIS,positive.getAxis());
        if(positive.getAxisDirection()==Direction.AxisDirection.NEGATIVE)
            result=result.setValue(NEGATIVE_END,state.getValue(POSITIVE_END)).setValue(POSITIVE_END,state.getValue(NEGATIVE_END));
        return result;
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation) {
        return transformed(state,rotation.rotate(Direction.fromAxisAndDirection(state.getValue(AXIS),Direction.AxisDirection.POSITIVE)));
    }
    @Override public BlockState mirror(BlockState state,Mirror mirror) {
        return transformed(state,mirror.mirror(Direction.fromAxisAndDirection(state.getValue(AXIS),Direction.AxisDirection.POSITIVE)));
    }
    @Override public net.minecraft.world.InteractionResult onWrenched(BlockState state,net.minecraft.world.item.context.UseOnContext context) {
        var tank=context.getLevel().getBlockEntity(context.getClickedPos());
        if(tank instanceof HorizontalSmartTankBlockEntity horizontal) {
            if(!context.getLevel().isClientSide()) {
                var root=horizontal.getControllerBE();
                if(root instanceof HorizontalSmartTankBlockEntity horizontalRoot) horizontalRoot.toggleWindows();
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return net.minecraft.world.InteractionResult.PASS;
    }
    @Override public BlockEntityType<? extends SmartFluidTankBlockEntity> getBlockEntityType() { return CopperDynamics.HORIZONTAL_SMART_TANK_BE.get(); }
}
