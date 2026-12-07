package dev.ccd.api;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** World-space opening and outward approach normal, shared by IK and transfer effects. */
public record PipetteDock(Vec3 contact, Vec3 normal) {
    public PipetteDock {
        if (!Double.isFinite(contact.lengthSqr()) || !Double.isFinite(normal.lengthSqr()) || normal.lengthSqr()<1e-8)
            throw new IllegalArgumentException("Invalid pipette dock");
        normal=normal.normalize();
    }
    public interface Provider {
        /** Return null to use the block's shape. Do not modify world or inventory state. */
        PipetteDock pipetteDock(Direction selectedFace);
    }
}
