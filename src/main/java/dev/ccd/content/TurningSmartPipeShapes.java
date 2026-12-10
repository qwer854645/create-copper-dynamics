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
            var boxes = new java.util.ArrayList<double[]>();
            java.util.Collections.addAll(boxes, new double[][] {{3,3,3,13,13,13},{0,4,4,4,12,12},{0,3,3,2,13,13},
                {4,4,0,12,12,4},{3,3,0,13,13,2},{3,3,13,13,13,15}});
            // Stair-step the two supplied 45-degree housings so picking reaches the visible filter.
            for (var housing : new double[][] {{4.5,5,7.15,11.5,12,12.15},{3.9,4.4,4.15,12.1,12.6,7.15}}) {
                for (double y = housing[1]; y < housing[4]; y += .5)
                    for (double z = housing[2]; z < housing[5]; z += .5) {
                        double y2 = Math.min(y + .5, housing[4]), z2 = Math.min(z + .5, housing[5]);
                        boxes.add(new double[] {housing[0], 12 + (y - 12 - (z2 - 13)) / Math.sqrt(2),
                            13 + (y - 12 + z - 13) / Math.sqrt(2), housing[3],
                            12 + (y2 - 12 - (z - 13)) / Math.sqrt(2),
                            13 + (y2 - 12 + z2 - 13) / Math.sqrt(2)});
                    }
            }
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
