package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ccd.content.WireMeshLavaCageBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Fixed source surface half a pixel beneath the thickened grate's underside. */
public final class LavaCageRenderer implements BlockEntityRenderer<WireMeshLavaCageBlockEntity> {
    public LavaCageRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(WireMeshLavaCageBlockEntity entity, float partialTicks, PoseStack pose,
        MultiBufferSource buffers, int light, int overlay) {
        var fluid=entity.getTankInventory().getFluid();
        if(fluid.isEmpty())return;
        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
            2.01f/16,9.01f/16,2.01f/16,13.99f/16,14.5f/16,13.99f/16,
            buffers,pose,net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,false,true);
    }
}
