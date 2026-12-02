package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.ccd.content.FluidAccessBlock;
import dev.ccd.content.FluidAccessBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Raised filter faces use surrounding light, not the opaque casing's interior. */
public final class FluidBridgeRenderer extends SmartBlockEntityRenderer<FluidAccessBlockEntity> {
    public FluidBridgeRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderSafe(FluidAccessBlockEntity entity,float partialTicks,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var level=entity.getLevel();
        if(level!=null){
            var axis=entity.getBlockState().getValue(FluidAccessBlock.FACING).getAxis();
            for(var side:Direction.values())if(side.getAxis()==axis){
                var pos=entity.getBlockPos().relative(side);
                if(!level.hasChunkAt(pos))continue;
                int adjacent=LevelRenderer.getLightColor(level,pos);
                light=LightTexture.pack(Math.max(LightTexture.block(light),LightTexture.block(adjacent)),
                    Math.max(LightTexture.sky(light),LightTexture.sky(adjacent)));
            }
        }
        super.renderSafe(entity,partialTicks,pose,buffers,light,overlay);
    }
}
