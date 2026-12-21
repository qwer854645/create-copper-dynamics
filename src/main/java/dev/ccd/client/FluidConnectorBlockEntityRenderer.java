package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class FluidConnectorBlockEntityRenderer<T extends SmartBlockEntity> extends SmartBlockEntityRenderer<T> {
    public FluidConnectorBlockEntityRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderSafe(T entity,float partialTicks,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        super.renderSafe(entity,partialTicks,pose,buffers,light,overlay);
        FluidContainerAttachmentRenderer.render(entity,pose,buffers,light,overlay);
    }
}
