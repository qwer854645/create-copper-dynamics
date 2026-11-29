package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ccd.content.CreativeDeliveryTankBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

public final class CreativeDeliveryTankRenderer extends SafeBlockEntityRenderer<CreativeDeliveryTankBlockEntity>{
    public CreativeDeliveryTankRenderer(BlockEntityRendererProvider.Context context){}
    @Override protected void renderSafe(CreativeDeliveryTankBlockEntity be,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        PumpContainerAttachmentRenderer.render(be,pose,buffers,light,overlay);
        var fluid=be.displayFluid();if(fluid.isEmpty())return;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        switch(be.getBlockState().getValue(dev.ccd.content.CreativeDeliveryTankBlock.FACING)){
            case DOWN->pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
            case NORTH->pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
            case SOUTH->pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
            case EAST->{pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90));pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));}
            case WEST->{pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90));pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));}
            default->{}
        }
        pose.translate(-.5,-.5,-.5);
        net.createmod.catnip.platform.NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
            1.01f/16,4.01f/16,1.01f/16,14.99f/16,11.99f/16,14.99f/16,buffers,pose,light,false,true);
        pose.popPose();
    }
}
