package dev.ccd.content;

import com.mojang.serialization.MapCodec;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A passive attachment: the backing atomizer owns all fluid and kinetic power. */
public final class AtomizerDiffuserBlock extends SprinklerBlock {
    public static final MapCodec<AtomizerDiffuserBlock> CODEC=simpleCodec(AtomizerDiffuserBlock::new);
    public AtomizerDiffuserBlock(Properties properties){super(properties);}
    @Override protected boolean directional(){return true;}
    @Override protected MapCodec<? extends DirectionalBlock> codec(){return CODEC;}
    @Override public BlockEntityType<? extends SprinklerBlockEntity> getBlockEntityType(){return CopperDynamics.ATOMIZER_DIFFUSER_BE.get();}
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){
        return com.simibubi.create.AllShapes.NOZZLE.get(state.getValue(FACING));
    }
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        Direction facing=state.getValue(FACING);
        return level.getBlockEntity(pos.relative(facing.getOpposite())) instanceof FluidAtomizerBlockEntity atomizer
            && atomizer.getAirflowOriginSide()==facing;
    }
    @Override public void neighborChanged(BlockState state,net.minecraft.world.level.Level level,BlockPos pos,net.minecraft.world.level.block.Block block,BlockPos from,boolean moving){
        if(!level.isClientSide()&&!canSurvive(state,level,pos))level.destroyBlock(pos,true);
    }
}
