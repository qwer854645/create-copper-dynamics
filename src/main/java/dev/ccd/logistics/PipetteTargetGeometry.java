package dev.ccd.logistics;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Scope the native solver's wrist-to-tip length to CCD pipettes only. */
public final class PipetteTargetGeometry {
    private static final ThreadLocal<Boolean> SOLVING = new ThreadLocal<>();
    private PipetteTargetGeometry() {}
    public static boolean isSolving() { return Boolean.TRUE.equals(SOLVING.get()); }
    public static ArmAngleTarget solve(BlockPos base, Vec3 contact, Direction direction, boolean ceiling) {
        var previous = SOLVING.get();
        SOLVING.set(true);
        try { return new ArmAngleTarget(base, contact, direction, ceiling); }
        finally {
            if (previous == null) SOLVING.remove();
            else SOLVING.set(previous);
        }
    }
}
