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
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> CCD_PACKAGE_METHOD=new ClassValue<>() {
        @Override protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> type){
            try{return java.util.Optional.of(type.getMethod("getPackage"));}
            catch(ReflectiveOperationException error){return java.util.Optional.empty();}
        }
    };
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
