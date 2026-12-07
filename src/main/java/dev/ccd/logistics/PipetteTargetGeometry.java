package dev.ccd.logistics;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Scope the native solver's wrist-to-tip length to CCD pipettes only. */
public final class PipetteTargetGeometry {
    private static final ThreadLocal<Vec3> SOLVING = new ThreadLocal<>();
    private PipetteTargetGeometry() {}
    public static Vec3 wristOffset(Vec3 original) {
        var normal = SOLVING.get();
        return normal == null ? original : normal.scale(15 / 16d);
    }
    public static ArmAngleTarget solve(BlockPos base, Vec3 contact, Direction direction, Vec3 normal, boolean ceiling) {
        var previous = SOLVING.get();
        SOLVING.set(normal);
        try { return new ArmAngleTarget(base, contact, direction, ceiling); }
        finally {
            if (previous == null) SOLVING.remove();
            else SOLVING.set(previous);
        }
    }
}
