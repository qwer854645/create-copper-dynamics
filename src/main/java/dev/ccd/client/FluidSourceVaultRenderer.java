package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ccd.content.FluidSourceVaultBlock;
import dev.ccd.content.FluidSourceVaultBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** One fluid volume inside the user's 3x3x3 shell, proportional to activation capacity. */
public final class FluidSourceVaultRenderer implements BlockEntityRenderer<FluidSourceVaultBlockEntity> {
    public FluidSourceVaultRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(FluidSourceVaultBlockEntity entity,float partialTicks,PoseStack pose,
        MultiBufferSource buffers,int light,int overlay){
        var fluid=entity.tank.getFluid();
        if(fluid.isEmpty())return;
        float fill=net.minecraft.util.Mth.clamp((float)((double)fluid.getAmount()/entity.tank.getCapacity()),0,1);
        if(fill<=0)return;
        pose.pushPose();
        // The entity sits at the bottom-center shell; the model is centered one block along UP.
        Direction up=entity.getBlockState().getValue(FluidSourceVaultBlock.UP);
        pose.translate(up.getStepX(),up.getStepY(),up.getStepZ());
        pose.translate(.5,.5,.5);
        switch(up){
            case DOWN->pose.mulPose(Axis.XP.rotationDegrees(180));
            case NORTH->pose.mulPose(Axis.XP.rotationDegrees(-90));
            case SOUTH->pose.mulPose(Axis.XP.rotationDegrees(90));
            case EAST->{pose.mulPose(Axis.YP.rotationDegrees(-90));pose.mulPose(Axis.XP.rotationDegrees(-90));}
            case WEST->{pose.mulPose(Axis.YP.rotationDegrees(90));pose.mulPose(Axis.XP.rotationDegrees(-90));}
            default->{}
        }
        pose.translate(-.5,-.5,-.5);
        // All six glass faces are recessed to -12/28 pixels in the revised model.
        float bottom=-11.99f/16,top=bottom+(39.98f/16)*fill;
        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
            -11.99f/16,bottom,-11.99f/16,27.99f/16,top,27.99f/16,
            // The revised shell has a bottom window: include the fluid's downward
            // face as well as its sides/top. Keep native lighter-than-air handling.
            buffers,pose,light,true,true);
        pose.popPose();
    }

    @Override public AABB getRenderBoundingBox(FluidSourceVaultBlockEntity entity){
        var center=entity.getBlockPos().relative(entity.getBlockState().getValue(FluidSourceVaultBlock.UP));
        return new AABB(center).inflate(1);
    }
}
