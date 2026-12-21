package dev.ccd.content;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Solid model envelopes in model coordinates; rotations follow the blockstate models. */
final class MachineShapes {
    private static final Map<BlockState, VoxelShape> CACHE = new ConcurrentHashMap<>();
    private static final VoxelShape BOOSTER = boxes(
        2,2,2,14,14,14, 4,0,4,12,4,12, 3,0,3,13,2,13,
        4,12,4,12,16,12, 3,14,3,13,16,13);
    private static final VoxelShape BIDIRECTIONAL = Shapes.or(BOOSTER,
        boxes(3,3,1,13,13,2, 3,3,14,13,13,15));
    private static final VoxelShape BIDIRECTIONAL_CROSS = rotateZ(BIDIRECTIONAL);
    private static final VoxelShape TURNING_BODY = boxes(
        2,2,4,14,12,14, 2,2,2,14,14,4, 2,12,4,14,14,14,
        4,12,4,12,16,12, 3,14,3,13,16,13,
        4,4,0,12,12,4, 3,3,0,13,13,2);
    private static final VoxelShape TURNING = Shapes.or(TURNING_BODY,
        boxes(1,4,4,2,12,12, 14,4,4,15,12,12));
    private static final VoxelShape VERTICAL_TURNING = Shapes.or(TURNING_BODY,
        boxes(4,4,14,12,12,15, 4,1,4,12,2,12));
    private static final VoxelShape REDSTONE = boxes(
        2,2,2,14,14,14, 4,4,0,12,12,4, 3,3,0,13,13,2,
        4,4,12,12,12,16, 3,3,14,13,13,16);
    // Like the native pump, use a square body envelope rather than following rotating gear teeth.
    private static final VoxelShape BUFFER = boxes(
        0,0,0,16,6,16,
        0,6,0,16,13,16,
        2,13,2,14,16,14);
    private static final VoxelShape METER_BODY = boxes(
        1.95,2,.95,13.95,14,14.95, 1,0,0,15,2,16,
        4,4,0,12,12,4, 3,3,0,13,13,2, 4,4,12,12,12,16, 3,3,14,13,13,16);
    private static final VoxelShape METER_HEAD = boxes(14,3,3,16,13,13, 15.5,5.2,5.2,16.5,6.3,6.3);
    private static final VoxelShape TRANSMITTER = boxes(
        0,0,8,16,16,16, 2,2,4,14,14,8, 4,4,0,12,12,4, 3,3,0,13,13,2);
    private static final VoxelShape OMNI_BODY = boxes(2,2,2,14,14,14);
    private static final VoxelShape OMNI_PORT = boxes(4,4,0,12,12,4, 3,3,0,13,13,2);
    private static final VoxelShape OMNI_SHAFT = boxes(3,3,.5,13,13,2.5);
    // x/y quarter turns, indexed by facing and then roll; shared by the two turning models.
    private static final int[][][] TURNING_ROTATIONS = {
        {{3,2},{0,1},{1,0},{2,1}}, {{3,3},{2,2},{1,1},{0,2}},
        {{3,0},{2,3},{1,2},{0,3}}, {{3,1},{0,0},{1,3},{2,0}},
        {{0,0},{0,1},{0,2},{0,3}}, {{2,2},{2,3},{2,0},{2,1}}
    };
    private static final int[][][] BIDIRECTIONAL_ROTATIONS = {
        {{2,1},{3,2},{0,1},{1,0}}, {{2,2},{1,1},{0,2},{3,3}},
        {{0,3},{3,0},{2,3},{1,2}}, {{0,0},{1,3},{2,0},{3,1}},
        {{0,0},{0,1},{0,2},{0,3}}, {{2,2},{2,3},{2,0},{2,1}}
    };

    private MachineShapes() {}

    static VoxelShape get(BlockState state) { return CACHE.computeIfAbsent(state, MachineShapes::build); }

    private static VoxelShape build(BlockState state) {
        if(state.getBlock() instanceof ThreeWayValveBlock){
            var front=state.getValue(ThreeWayValveBlock.FACING);
            var branch=ThreeWayValveBlock.branch(state);
            var shape=boxes(3,3,3,13,13,13);
            for(var side:new Direction[]{front,front.getOpposite(),branch})
                shape=Shapes.or(shape,fromNorth(OMNI_PORT,side));
            // Both gauges lie on the axis perpendicular to the three-port plane.
            var normal=front.getAxis()!=Direction.Axis.X&&branch.getAxis()!=Direction.Axis.X?Direction.EAST
                :front.getAxis()!=Direction.Axis.Y&&branch.getAxis()!=Direction.Axis.Y?Direction.UP:Direction.SOUTH;
            var dial=boxes(3,3,1.98,13,13,3);
            return Shapes.or(shape,fromNorth(dial,normal),fromNorth(dial,normal.getOpposite())).optimize();
        }
        if (state.getBlock() instanceof OmniPumpBlock) {
            var shape = OMNI_BODY;
            for (var side : Direction.values()) {
                int mode = OmniPumpBlock.mode(state,side);
                if (mode != OmniPumpBlock.CLOSED)
                    shape = Shapes.or(shape,fromNorth(mode == OmniPumpBlock.SHAFT ? OMNI_SHAFT : OMNI_PORT,side));
            }
            return shape.optimize();
        }
        if (state.getBlock() instanceof FluidTransmitterBlock)
            return fromNorth(TRANSMITTER,state.getValue(FluidTransmitterBlock.FACING));
        if (state.getBlock() instanceof FlowMeterBlock) {
            var axis = FluidPropagator.getStraightPipeAxis(state);
            int y = switch (state.getValue(FlowMeterBlock.FACING)) {
                case SOUTH -> 1; case WEST -> 2; case NORTH -> 3; default -> 0;
            };
            var body = axis == Direction.Axis.Y ? rotate(METER_BODY,1,(y+1)%4)
                : rotate(METER_BODY,0,axis == Direction.Axis.X ? 1 : 0);
            return Shapes.or(body,rotate(METER_HEAD,0,y)).optimize();
        }
        var facing = state.getValue(PumpBlock.FACING);
        int index = switch (facing) {
            case NORTH -> 0; case EAST -> 1; case SOUTH -> 2;
            case WEST -> 3; case UP -> 4; case DOWN -> 5;
        };
        if (state.getBlock() instanceof TurningBoosterPumpBlock) {
            int roll = state.getValue(TurningBoosterPumpBlock.ROLL);
            var shape = state.getBlock() instanceof VerticalTurningBoosterPumpBlock ? VERTICAL_TURNING : TURNING;
            // Cross models rotate the local UP port to WEST before the blockstate rotation.
            if (index < 4 && roll % 2 == 1) shape = rotateZ(shape);
            var rotation = TURNING_ROTATIONS[index][roll];
            return rotate(shape,rotation[0],rotation[1]);
        }
        if (state.getBlock() instanceof BidirectionalFluidPumpBlock) {
            int roll = state.getValue(BidirectionalFluidPumpBlock.ROLL);
            var rotation = BIDIRECTIONAL_ROTATIONS[index][roll];
            return rotate(index < 4 && roll % 2 == 0 ? BIDIRECTIONAL_CROSS : BIDIRECTIONAL,
                rotation[0],rotation[1]);
        }
        if (state.getBlock() instanceof RedstoneFluidPumpBlock) {
            return rotate(REDSTONE,index == 4 ? 3 : index == 5 ? 1 : 0,index < 4 ? index : 0);
        }
        var shape = state.getBlock() instanceof BufferPumpBlock ? BUFFER : BOOSTER;
        return rotate(shape,index == 4 ? 0 : index == 5 ? 2 : 1,index < 4 ? index : 0);
    }

    private static VoxelShape boxes(double... bounds) {
        var shape = Shapes.empty();
        for (int i=0;i<bounds.length;i+=6)
            shape = Shapes.or(shape,Block.box(bounds[i],bounds[i+1],bounds[i+2],bounds[i+3],bounds[i+4],bounds[i+5]));
        return shape.optimize();
    }

    private static VoxelShape rotate(VoxelShape shape,int x,int y) {
        for (int i=0;i<x;i++) shape = quarterTurn(shape,Direction.Axis.X);
        for (int i=0;i<y;i++) shape = quarterTurn(shape,Direction.Axis.Y);
        return shape;
    }

    private static VoxelShape rotateZ(VoxelShape shape) { return quarterTurn(shape,Direction.Axis.Z); }

    private static VoxelShape fromNorth(VoxelShape shape,Direction side) {
        return rotate(shape,side == Direction.UP ? 3 : side == Direction.DOWN ? 1 : 0,
            switch (side) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; });
    }

    private static VoxelShape quarterTurn(VoxelShape shape,Direction.Axis axis) {
        var result = new VoxelShape[]{Shapes.empty()};
        shape.forAllBoxes((x1,y1,z1,x2,y2,z2) -> {
            var box = switch (axis) {
                case X -> Shapes.box(x1,z1,1-y2,x2,z2,1-y1);
                case Y -> Shapes.box(1-z2,y1,x1,1-z1,y2,x2);
                case Z -> Shapes.box(1-y2,x1,z1,1-y1,x2,z2);
            };
            result[0] = Shapes.or(result[0],box);
        });
        return result[0].optimize();
    }
}
