package dev.ccd.compat;

import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Reuse Sable's own AirCurrent projection, including its cached containing sub-level.
 * No Sable classes are linked when the optional mod is absent. */
public final class SableAirflow {
    private SableAirflow() {}
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> PROJECTION=new ClassValue<>() {
        @Override protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            return projection(type,"sable$reverseProjectEntityBB",AABB.class);
        }
    };
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> POSITION=new ClassValue<>() {
        @Override protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            return projection(type,"sable$reverseProjectAllPositions",Vec3.class);
        }
    };
    private static java.util.Optional<java.lang.reflect.Method> projection(Class<?> type,String name,Class<?> result){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable"))return java.util.Optional.empty();
        for(var method:type.getMethods())if(method.getName().contains(name)&&method.getReturnType()==result
            &&java.util.Arrays.equals(method.getParameterTypes(),new Class<?>[]{Entity.class}))return java.util.Optional.of(method);
        org.slf4j.LoggerFactory.getLogger(SableAirflow.class).warn("Sable AirCurrent projection hook unavailable: {}",name);
        return java.util.Optional.empty();
    }
    public static AABB bounds(AirCurrent current,Entity entity){
        var method=PROJECTION.get(current.getClass());
        if(method.isEmpty())return entity.getBoundingBox();
        try{return (AABB)method.get().invoke(current,entity);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable airflow projection failed",error);}
    }
    public static Vec3 position(AirCurrent current,Entity entity){
        var method=POSITION.get(current.getClass());
        if(method.isEmpty())return entity.position();
        try{return (Vec3)method.get().invoke(current,entity);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable airflow position projection failed",error);}
    }
}
