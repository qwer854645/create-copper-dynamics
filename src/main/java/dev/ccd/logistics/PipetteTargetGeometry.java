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
        // The native wrist has pitch but no independent yaw. Project the requested
        // approach into the arm's radial plane so the tip remains reachable.
        var radial=contact.subtract(Vec3.atCenterOf(base)).multiply(1,0,1).normalize();
        var approach=radial.scale(normal.dot(radial)).add(0,normal.y,0);
        if(approach.lengthSqr()<1e-8)approach=new Vec3(0,1,0);
        SOLVING.set(approach.normalize());
        try {
            var target=new ArmAngleTarget(base,contact,direction,ceiling);
            var angles=(dev.ccd.mixin.PipetteAnglesAccessor)(Object)target;
            // Native item claws assume the tip remains outward from the base.
            // A long pipette can point back towards it; retain the signed radial
            // component instead of folding it with horizontal length().
            var frame=new org.joml.Matrix4f().translation(.5f,.5f,.5f);
            if(ceiling)frame.rotateX((float)Math.PI);
            frame.translate(0,.375f,0).rotateY(rad(angles.ccd$base()));
            var relative=contact.subtract(Vec3.atLowerCornerOf(base));
            var local=frame.invert().transformPosition(new org.joml.Vector3f((float)relative.x,(float)relative.y,(float)relative.z));
            var wrist=new org.joml.Matrix4f().rotateX(rad(angles.ccd$lower())).translate(0,0,-.875f)
                .rotateX(rad(angles.ccd$upper()-180)).translate(0,0,-.9375f).transformPosition(new org.joml.Vector3f());
            var delta=local.sub(wrist);
            float pitch=(float)Math.toDegrees(Math.atan2(delta.y,-delta.z));
            angles.ccd$head(pitch-angles.ccd$lower()-angles.ccd$upper()+225);
            return target;
        }
        finally {
            if (previous == null) SOLVING.remove();
            else SOLVING.set(previous);
        }
    }
    private static float rad(float degrees){return degrees*(float)Math.PI/180;}
}
