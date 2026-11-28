package dev.ccd.compat;

import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Reuse Sable's own AirCurrent projection, including its cached containing sub-level.
 * No Sable classes are linked when the optional mod is absent. */
public final class SableAirflow {
    private SableAirflow() {}
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> PROJECTION=new ClassValue<>() {
        @Override protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            if(!net.neoforged.fml.ModList.get().isLoaded("sable"))return java.util.Optional.empty();
            for(var method:type.getMethods())if(method.getName().contains("sable$reverseProjectEntityBB")
                &&method.getReturnType()==AABB.class&&java.util.Arrays.equals(method.getParameterTypes(),new Class<?>[]{Entity.class}))return java.util.Optional.of(method);
            org.slf4j.LoggerFactory.getLogger(SableAirflow.class).warn("Sable AirCurrent projection hook unavailable");
            return java.util.Optional.empty();
        }
    };
    public static AABB bounds(AirCurrent current,Entity entity){
        var method=PROJECTION.get(current.getClass());
        if(method.isEmpty())return entity.getBoundingBox();
        try{return (AABB)method.get().invoke(current,entity);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable airflow projection failed",error);}
    }
}
