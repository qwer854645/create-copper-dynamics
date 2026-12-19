package dev.ccd.content;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public abstract class SprinklerBlock extends net.minecraft.world.level.block.DirectionalBlock implements IBE<SprinklerBlockEntity>, IWrenchable {
    protected abstract VoxelShape baseShape();
    public SprinklerBlock(Properties properties) { super(properties);registerDefaultState(defaultBlockState().setValue(FACING,net.minecraft.core.Direction.DOWN)); }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getClickedFace());}
    @Override public BlockState getRotatedBlockState(BlockState state,net.minecraft.core.Direction side){
        var facing=state.getValue(FACING);var axis=side.getAxis()==facing.getAxis()?(facing.getAxis()==net.minecraft.core.Direction.Axis.Y?net.minecraft.core.Direction.Axis.X:net.minecraft.core.Direction.Axis.Y):side.getAxis();
        return state.setValue(FACING,facing.getClockWise(axis));
    }
    @Override public BlockState rotate(BlockState state,net.minecraft.world.level.block.Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override public BlockState mirror(BlockState state,net.minecraft.world.level.block.Mirror mirror){return state.setValue(FACING,mirror.mirror(state.getValue(FACING)));}
    public static net.minecraft.world.phys.Vec3 orient(net.minecraft.world.phys.Vec3 v,net.minecraft.core.Direction facing){
        return switch(facing){case DOWN->v;case UP->new net.minecraft.world.phys.Vec3(v.x,-v.y,-v.z);
            case NORTH->new net.minecraft.world.phys.Vec3(v.x,-v.z,v.y);case SOUTH->new net.minecraft.world.phys.Vec3(-v.x,-v.z,-v.y);
            case EAST->new net.minecraft.world.phys.Vec3(-v.y,-v.z,v.x);case WEST->new net.minecraft.world.phys.Vec3(v.y,-v.z,-v.x);};
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var result=Shapes.empty();
        for(var box:baseShape().toAabbs()){
            var a=orient(new net.minecraft.world.phys.Vec3(box.minX-.5,box.minY-.5,box.minZ-.5),state.getValue(FACING));
            var b=orient(new net.minecraft.world.phys.Vec3(box.maxX-.5,box.maxY-.5,box.maxZ-.5),state.getValue(FACING));
            result=Shapes.or(result,Shapes.create(new net.minecraft.world.phys.AABB(a.add(.5,.5,.5),b.add(.5,.5,.5))));
        }
        return result;
    }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1; }
    @Override public Class<SprinklerBlockEntity> getBlockEntityClass() { return SprinklerBlockEntity.class; }
    @Override public abstract BlockEntityType<? extends SprinklerBlockEntity> getBlockEntityType();
    @Override public void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) IBE.onRemove(state,level,pos,next);
        super.onRemove(state,level,pos,next,moving);
    }
}
