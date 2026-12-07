package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class FluidArmRenderer extends com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer<ArmBlockEntity> {
    public FluidArmRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderSafe(ArmBlockEntity arm,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var state=arm.getBlockState();
        // This renderer owns the whole arm, even when Flywheel is enabled globally.
        // The parent skips its cog in that case, assuming an instanced visual owns it.
        renderRotatingBuffer(arm,getRotatedModel(arm,state),pose,
            buffers.getBuffer(net.minecraft.client.renderer.RenderType.cutoutMipped()),light);
        var access=(dev.ccd.mixin.FluidArmAccessor)(Object)arm;
        var transform=dev.engine_room.flywheel.lib.transform.TransformStack.of(pose);
        pose.pushPose();
        transform.center();
        if(state.getValue(com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock.CEILING))transform.rotateXDegrees(180);
        ArmRenderer.transformBase(transform,access.ccd$baseAngle().getValue(pt));
        draw(com.simibubi.create.AllPartialModels.ARM_BASE,state,pose,buffers,light,overlay);
        ArmRenderer.transformLowerArm(transform,access.ccd$lowerAngle().getValue(pt)-135);
        draw(com.simibubi.create.AllPartialModels.ARM_LOWER_BODY,state,pose,buffers,light,overlay);
        ArmRenderer.transformUpperArm(transform,access.ccd$upperAngle().getValue(pt)-90);
        draw(com.simibubi.create.AllPartialModels.ARM_UPPER_BODY,state,pose,buffers,light,overlay);
        ArmRenderer.transformHead(transform,access.ccd$headAngle().getValue(pt));
        // Liquid and barrel now share the exact wrist matrix. No item renderer,
        // FIXED transform, item scale, or separate instanced transform is involved.
        var fluid=dev.ccd.content.FluidPackageItem.contents(access.ccd$held());
        if(!fluid.isEmpty()) {
            float fill=Math.clamp(fluid.getAmount()/(float)dev.ccd.logistics.FluidArmPoint.BATCH,0,1);
            net.createmod.catnip.platform.NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                -1.65f/16,-1.65f/16,-10.8f/16,1.65f/16,1.65f/16,(-10.8f+5.6f*fill)/16,
                buffers,pose,light,false,true);
        }
        draw(access.ccd$goggles()?com.simibubi.create.AllPartialModels.ARM_CLAW_BASE_GOGGLES:
            com.simibubi.create.AllPartialModels.ARM_CLAW_BASE,state,pose,buffers,light,overlay);
        pose.popPose();
        com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer.renderOnBlockEntity(arm,pt,pose,buffers,light,overlay);
    }
    private static void draw(dev.engine_room.flywheel.lib.model.baked.PartialModel model,
        net.minecraft.world.level.block.state.BlockState state,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        net.createmod.catnip.render.CachedBuffers.partial(FluidArmModels.select(model,state),state)
            .light(light).overlay(overlay).renderInto(pose,buffers.getBuffer(net.minecraft.client.renderer.RenderType.cutoutMipped()));
    }
    @Override public boolean shouldRenderOffScreen(ArmBlockEntity arm){return true;}
    @Override protected net.createmod.catnip.render.SuperByteBuffer getRotatedModel(ArmBlockEntity arm,
        net.minecraft.world.level.block.state.BlockState state) {
        return net.createmod.catnip.render.CachedBuffers.partial(com.simibubi.create.AllPartialModels.ARM_COG,state);
    }
}
