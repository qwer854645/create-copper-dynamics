package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.fluids.drain.*;
import dev.ccd.content.SmartItemDrainBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Keep native transported-item animation while showing all independent stored fluids. */
public final class SmartItemDrainRenderer extends ItemDrainRenderer {
    public SmartItemDrainRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderFluid(ItemDrainBlockEntity entity,float partialTicks,PoseStack pose,MultiBufferSource buffers,int light){
        var drain=(SmartItemDrainBlockEntity)entity;
        float y=5/16f;
        for(var segment:drain.storage().getTanks()){
            var fluid=segment.getRenderedFluid();float height=segment.getFluidLevel().getValue(partialTicks)*(7/48f);
            if(fluid.isEmpty()||height<=0)continue;
            net.createmod.catnip.platform.NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                2/16f,y,2/16f,14/16f,y+height,14/16f,buffers,pose,light,false,false);
            y+=height;
        }
    }
}
