package dev.ccd.content;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class TurningSmartPipeShapes {
    private static final Map<BlockState,VoxelShape> CACHE = new ConcurrentHashMap<>();
    private TurningSmartPipeShapes() {}
    static VoxelShape get(BlockState state) {
        return CACHE.computeIfAbsent(state, key -> {
            var shape = Shapes.empty();
            // Create's four simple floor-mounted smart-pipe housing steps, plus the elbow ports.
            double[][] boxes = {{3,3,3,13,13,13},{0,4,4,4,12,12},{0,3,3,2,13,13},
                {4,4,0,12,12,4},{3,3,0,13,13,2},{3,3,13,13,13,15},
                {5,13,3,11,14,11},{5,14,4,11,15,10},{5,15,5,11,16,9},{5,16,6,11,17,8}};
            for(var box:boxes) {
                double[] min={16,16,16},max={0,0,0};
                for(int x=0;x<2;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++) {
                    double[] local={box[x*3]-8,box[1+y*3]-8,box[2+z*3]-8};
                    double[] point={8,8,8};
                    for(int axis=0;axis<3;axis++) {
                        var direction=TurningSmartPipeBlock.side(key,Direction.fromAxisAndDirection(Direction.Axis.values()[axis],Direction.AxisDirection.POSITIVE));
                        point[0]+=local[axis]*direction.getStepX();point[1]+=local[axis]*direction.getStepY();point[2]+=local[axis]*direction.getStepZ();
                    }
                    for(int axis=0;axis<3;axis++){min[axis]=Math.min(min[axis],point[axis]);max[axis]=Math.max(max[axis],point[axis]);}
                }
                shape=Shapes.or(shape,Block.box(min[0],min[1],min[2],max[0],max[1],max[2]));
            }
            return shape.optimize();
        });
    }
}
