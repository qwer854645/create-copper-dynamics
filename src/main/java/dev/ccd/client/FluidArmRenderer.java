package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class FluidArmRenderer extends ArmRenderer {
    public FluidArmRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderSafe(ArmBlockEntity arm,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        super.renderSafe(arm,pt,pose,buffers,light,overlay);
        var state=arm.getBlockState();
        var access=(dev.ccd.mixin.FluidArmAccessor)(Object)arm;
        var transform=dev.engine_room.flywheel.lib.transform.TransformStack.of(pose);
        pose.pushPose();
        transform.center();
        if(state.getValue(com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock.CEILING))transform.rotateXDegrees(180);
        ArmRenderer.transformBase(transform,access.ccd$baseAngle().getValue(pt));
        ArmRenderer.transformLowerArm(transform,access.ccd$lowerAngle().getValue(pt)-135);
        ArmRenderer.transformUpperArm(transform,access.ccd$upperAngle().getValue(pt)-90);
        ArmRenderer.transformHead(transform,access.ccd$headAngle().getValue(pt));
        if(state.getValue(com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock.CEILING)&&access.ccd$goggles())
            transform.rotateZDegrees(180);
        // Match the native barrel wrist matrix in both ordinary and instanced rendering.
        var fluid=dev.ccd.content.FluidPackageItem.contents(access.ccd$held());
        if(!fluid.isEmpty()) {
            float fill=Math.clamp(fluid.getAmount()/(float)dev.ccd.logistics.FluidArmPoint.BATCH,0,1);
            net.createmod.catnip.platform.NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                -1.65f/16,-1.65f/16,-10.8f/16,1.65f/16,1.65f/16,(-10.8f+5.6f*fill)/16,
                buffers,pose,light,false,true);
        }
        pose.popPose();
        com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer.renderOnBlockEntity(arm,pt,pose,buffers,light,overlay);
    }
}
