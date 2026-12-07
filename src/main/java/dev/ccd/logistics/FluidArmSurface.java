package dev.ccd.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Resolve the accessible surface from the block's shape, rather than its unit cube. */
public final class FluidArmSurface {
    private FluidArmSurface() {}
    public static Vec3 contact(VoxelShape shape, BlockPos pos, Direction face) {
        var normal = Vec3.atLowerCornerOf(face.getNormal());
        if (shape.isEmpty()) return Vec3.atCenterOf(pos).add(normal.scale(.5));
        var bounds = shape.bounds();
        var center = bounds.getCenter();
        double reach = Math.max(bounds.getXsize(), Math.max(bounds.getYsize(), bounds.getZsize())) + 1;
        var origin = Vec3.atLowerCornerOf(pos);
        var hit = shape.clip(origin.add(center).add(normal.scale(reach)),
            origin.add(center).subtract(normal.scale(reach)), pos);
        if (hit != null) return hit.getLocation();
        // A hollow centre can miss every component. Choose an actual exposed face
        // near that centre, never a point floating in the enclosing bounding box.
        Vec3 closest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (var box : shape.toAabbs()) {
            var candidate = box.getCenter();
            candidate = switch (face) {
                case EAST -> new Vec3(box.maxX,candidate.y,candidate.z);
                case WEST -> new Vec3(box.minX,candidate.y,candidate.z);
                case UP -> new Vec3(candidate.x,box.maxY,candidate.z);
                case DOWN -> new Vec3(candidate.x,box.minY,candidate.z);
                case SOUTH -> new Vec3(candidate.x,candidate.y,box.maxZ);
                case NORTH -> new Vec3(candidate.x,candidate.y,box.minZ);
            };
            var outside = origin.add(candidate).add(normal.scale(reach));
            var surface = shape.clip(outside,origin.add(candidate).subtract(normal.scale(reach)),pos);
            if (surface == null) continue;
            var local = surface.getLocation().subtract(origin);
            var transverse = local.subtract(center);
            double score = transverse.lengthSqr() - Math.pow(transverse.dot(normal),2);
            if (score < distance) { distance = score; closest = surface.getLocation(); }
        }
        return closest == null ? origin.add(center) : closest;
    }
}
