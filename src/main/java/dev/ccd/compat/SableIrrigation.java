package dev.ccd.compat;

import java.lang.reflect.Method;
import java.util.*;
import java.util.function.BiFunction;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Optional Sable public pose API. All spray geometry remains in its owning block space. */
public final class SableIrrigation {
    private SableIrrigation() {}
    private static final class Api {
        static final Object HELPER;
        static final Method CONTAINING, POSE, FORWARD, INVERSE, INCLUDING;
        static {
            try {
                HELPER=Class.forName("dev.ryanhcode.sable.Sable").getField("HELPER").get(null);
                CONTAINING=HELPER.getClass().getMethod("getContaining",Level.class,Vec3i.class);
                POSE=Class.forName("dev.ryanhcode.sable.sublevel.SubLevel").getMethod("logicalPose");
                var pose=Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc");
                FORWARD=pose.getMethod("transformPosition",Vec3.class);
                INVERSE=pose.getMethod("transformPositionInverse",Vec3.class);
                INCLUDING=Arrays.stream(HELPER.getClass().getMethods()).filter(m->m.getName().equals("runIncludingSubLevels")
                    && m.getParameterTypes()[1]==Vec3.class).findFirst().orElseThrow();
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Sable irrigation API unavailable",error); }
        }
    }
    public static Object space(Level level,BlockPos pos) {
        if(!net.neoforged.fml.ModList.get().isLoaded("sable"))return null;
        try{return Api.CONTAINING.invoke(Api.HELPER,level,pos);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable irrigation space lookup failed",error);}
    }
    public static Vec3 toWorld(Object space,Vec3 point){return transform(space,point,false);}
    public static Vec3 toLocal(Object space,Vec3 point){return transform(space,point,true);}
    private static Vec3 transform(Object space,Vec3 point,boolean inverse){
        if(space==null)return point;
        try{return (Vec3)(inverse?Api.INVERSE:Api.FORWARD).invoke(Api.POSE.invoke(space),point);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable irrigation pose transform failed",error);}
    }
    public static AABB toWorld(Object space,AABB box){
        if(space==null)return box;
        AABB result=null;
        for(int x=0;x<2;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++){
            var p=toWorld(space,new Vec3(x==0?box.minX:box.maxX,y==0?box.minY:box.maxY,z==0?box.minZ:box.maxZ));
            var corner=new AABB(p,p);result=result==null?corner:result.minmax(corner);
        }
        return result;
    }
    /** Resolve actual block positions at a world point, including static terrain and intersecting sub-levels. */
    public static Set<BlockPos> blocksAt(Level level,Vec3 world,Object source){
        if(!net.neoforged.fml.ModList.get().isLoaded("sable"))return Set.of(BlockPos.containing(world));
        var result=new HashSet<BlockPos>();result.add(BlockPos.containing(world));
        BiFunction<Object,BlockPos,Object> visit=(space,pos)->{result.add(pos.immutable());return null;};
        try{Api.INCLUDING.invoke(Api.HELPER,level,world,true,source,visit);}
        catch(ReflectiveOperationException error){throw new IllegalStateException("Sable irrigation block projection failed",error);}
        if(source!=null)result.add(BlockPos.containing(toLocal(source,world)));
        return result;
    }
    /** Convert a block in any space to this irrigation source's local coordinates. */
    public static Vec3 blockInSource(Level level,BlockPos target,Object source){
        return toLocal(source,toWorld(space(level,target),Vec3.atCenterOf(target)));
    }
}
