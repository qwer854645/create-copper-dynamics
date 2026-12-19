package dev.ccd.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Model-space envelopes, rotated about the assembly centre and clipped to each shell cell. */
final class FluidSourceVaultShapes {
    private static final Map<BlockState,VoxelShape> CACHE = new ConcurrentHashMap<>();
    private static final List<AABB> PARTS = parts();
    private FluidSourceVaultShapes() {}

    static VoxelShape get(BlockState state) { return CACHE.computeIfAbsent(state,FluidSourceVaultShapes::build); }

    private static List<AABB> parts() {
        var boxes = new ArrayList<AABB>();
        // Closed glass volume: retain a solid tank, but inset the broad glass faces from the frame.
        boxes.add(new AABB(-12,-6,-12,28,22,28));
        boxes.add(new AABB(-14,-14,-14,30,-6,30));
        boxes.add(new AABB(-14,22,-14,30,30,30));
        for(int x:new int[]{-14,22})for(int z:new int[]{-14,22})
            boxes.add(new AABB(x,-6,z,x+8,22,z+8));
        // Corner reinforcement. Three short arms, rather than a full corner cube.
        for(int x:new int[]{-16,26})for(int y:new int[]{-16,26})for(int z:new int[]{-16,26}) {
            boxes.add(new AABB(x,y,z,x+6,y+6,z+6));
            boxes.add(new AABB(x,y<0?-10:16,z,x+6,y<0?0:26,z+6));
            boxes.add(new AABB(x<0?-10:16,y,z,x<0?0:26,y+6,z+6));
            boxes.add(new AABB(x,y,z<0?-10:16,x+6,y+6,z<0?0:26));
        }
        boxes.add(new AABB(3,-13,-16,13,-3,-13));
        boxes.add(new AABB(3,-13,29,13,-3,32));
        boxes.add(new AABB(-16,-13,3,-13,-3,13));
        boxes.add(new AABB(29,-13,3,32,-3,13));
        boxes.add(new AABB(24,-15,1,31,-1,15));
        boxes.add(new AABB(-15,-15,1,-8,-1,15));
        boxes.add(new AABB(1,-15,24,15,-1,31));
        boxes.add(new AABB(1,-15,-15,15,-1,-8));
        return List.copyOf(boxes);
    }

    private static Vec3 rotate(Vec3 p,Direction up) {
        return switch(up) {
            case UP -> p;
            case DOWN -> new Vec3(p.x,-p.y,-p.z);
            case NORTH -> new Vec3(p.x,p.z,-p.y);
            case SOUTH -> new Vec3(p.x,-p.z,p.y);
            case EAST -> new Vec3(p.y,-p.z,-p.x);
            case WEST -> new Vec3(-p.y,-p.z,p.x);
        };
    }

    private static VoxelShape build(BlockState state) {
        var up=state.getValue(FluidSourceVaultBlock.UP);
        var offset=new Vec3((state.getValue(FluidSourceVaultBlock.X)-1)*16,
            (state.getValue(FluidSourceVaultBlock.Y)-1)*16,(state.getValue(FluidSourceVaultBlock.Z)-1)*16);
        var shape=Shapes.empty();
        for(var box:PARTS) {
            var a=rotate(new Vec3(box.minX-8,box.minY-8,box.minZ-8),up).add(8,8,8).subtract(offset);
            var b=rotate(new Vec3(box.maxX-8,box.maxY-8,box.maxZ-8),up).add(8,8,8).subtract(offset);
            double x0=Math.max(0,Math.min(a.x,b.x)),y0=Math.max(0,Math.min(a.y,b.y)),z0=Math.max(0,Math.min(a.z,b.z));
            double x1=Math.min(16,Math.max(a.x,b.x)),y1=Math.min(16,Math.max(a.y,b.y)),z1=Math.min(16,Math.max(a.z,b.z));
            if(x1>x0&&y1>y0&&z1>z0)
                shape=Shapes.or(shape,Shapes.box(x0/16,y0/16,z0/16,x1/16,y1/16,z1/16));
        }
        return shape.optimize();
    }
}
