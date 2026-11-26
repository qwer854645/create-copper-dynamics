package dev.ccd.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Optional presentation-only bridge; cargo and the courier's transforms are untouched. */
@Pseudo
@Mixin(targets="com.nobodiiiii.createbiotech.content.allay.client.render.AllayCourierEntityRenderer$CourierAccessoriesLayer",remap=false)
abstract class BiotechAllayPackageMixin {
    private static final java.util.Map<BakedModel,double[]> CCD_BOUNDS=java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static double[] ccd$bounds(BakedModel model){
        double[] bounds={Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY};
        var random=net.minecraft.util.RandomSource.create(0);
        for(int side=-1;side<6;side++)for(var quad:model.getQuads(null,side<0?null:net.minecraft.core.Direction.values()[side],random)){
            var vertices=quad.getVertices();int stride=vertices.length/4;
            for(int vertex=0;vertex<4;vertex++)for(int axis=0;axis<3;axis++){
                float value=Float.intBitsToFloat(vertices[vertex*stride+axis]);
                bounds[axis]=Math.min(bounds[axis],value);bounds[axis+3]=Math.max(bounds[axis+3],value);
            }
        }
        return bounds;
    }
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> CCD_PACKAGE_METHOD=new ClassValue<>() {
        @Override protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            try{return java.util.Optional.of(type.getMethod("getPackage"));}
            catch(ReflectiveOperationException error){return java.util.Optional.empty();}
        }
    };
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="renderCargo",at=@At(value="INVOKE",
        target="Lcom/simibubi/create/foundation/item/render/PartialItemModelRenderer;render(Lnet/minecraft/client/resources/model/BakedModel;I)V"),require=0)
    private void ccd$fitAllay(com.simibubi.create.foundation.item.render.PartialItemModelRenderer renderer,BakedModel model,int light,
        com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original,
        @Coerce Object courier,PoseStack pose,MultiBufferSource buffers,int packedLight){
        boolean resize=false;
        try{
            var getter=CCD_PACKAGE_METHOD.get(courier.getClass());
            if(getter.isPresent()){
                var stack=(ItemStack)getter.get().invoke(courier);
                resize=stack.getItem() instanceof dev.ccd.content.FluidPackageItem
                    ||stack.getItem() instanceof dev.ccd.content.CompositePackageItem;
            }
        }catch(ReflectiveOperationException | RuntimeException | LinkageError ignored){}
        if(!resize){original.call(renderer,model,light);return;}
        var bounds=CCD_BOUNDS.computeIfAbsent(model,BiotechAllayPackageMixin::ccd$bounds);
        double scale=Math.min(6d/16/(bounds[3]-bounds[0]),Math.min(5d/16/(bounds[4]-bounds[1]),6d/16/(bounds[5]-bounds[2])));
        if(!Double.isFinite(scale)||scale<=0){original.call(renderer,model,light);return;}
        pose.pushPose();
        try{
            // PartialItemModelRenderer subtracts .5 from model coordinates.
            // Match Biotech's six-by-five-by-six cargo box at its native center.
            pose.translate(-.5,-3.5/16-.5,5d/16-.5);
            pose.scale((float)scale,(float)scale,(float)scale);
            pose.translate(.5-(bounds[0]+bounds[3])/2,.5-(bounds[1]+bounds[4])/2,.5-(bounds[2]+bounds[5])/2);
            original.call(renderer,model,light);
        }finally{pose.popPose();}
    }
    @Redirect(method="renderCargo",at=@At(value="INVOKE",target="Lnet/minecraft/client/resources/model/ModelManager;getModel(Lnet/minecraft/client/resources/model/ModelResourceLocation;)Lnet/minecraft/client/resources/model/BakedModel;"),require=0)
    private BakedModel ccd$actualPackage(ModelManager manager,ModelResourceLocation location,
        @Coerce Object courier,PoseStack pose,MultiBufferSource buffers,int light){
        var fallback=manager.getModel(location);
        try{
            var getter=CCD_PACKAGE_METHOD.get(courier.getClass());
            if(getter.isEmpty())return fallback;
            var stack=(ItemStack)getter.get().invoke(courier);
            if(!(stack.getItem() instanceof dev.ccd.content.FluidPackageItem)
                && !(stack.getItem() instanceof dev.ccd.content.CompositePackageItem))return fallback;
            var model=Minecraft.getInstance().getItemRenderer().getModel(stack,Minecraft.getInstance().level,null,0);
            return model==manager.getMissingModel()?fallback:model;
        }catch(ReflectiveOperationException | RuntimeException | LinkageError error){return fallback;}
    }
}
