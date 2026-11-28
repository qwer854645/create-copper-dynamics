package dev.ccd.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;

/** Match Sable's native mechanical-arm policy: targets share the arm's sub-level. */
public final class SableTargets {
    private SableTargets() {}
    private static final class Api {
        static final Object HELPER;
        static final java.lang.reflect.Method CONTAINING;
        static {
            try {
                HELPER=Class.forName("dev.ryanhcode.sable.Sable").getField("HELPER").get(null);
                CONTAINING=HELPER.getClass().getMethod("getContaining",Level.class,Vec3i.class);
            }catch(ReflectiveOperationException error){throw new IllegalStateException("Sable target API unavailable",error);}
        }
    }
    public static boolean sameSpace(Level level,BlockPos source,BlockPos target){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable"))return true;
        try{return Api.CONTAINING.invoke(Api.HELPER,level,source)==Api.CONTAINING.invoke(Api.HELPER,level,target);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable target lookup failed",error);}
    }
}
