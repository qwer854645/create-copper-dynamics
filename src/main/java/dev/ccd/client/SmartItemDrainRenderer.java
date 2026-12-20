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
        float total=0;
        for(var segment:drain.storage().getTanks())if(!segment.getRenderedFluid().isEmpty())total+=segment.getTotalUnits(partialTicks);
        if(total<1)return;
        float fill=net.minecraft.util.Mth.clamp(total/(SmartItemDrainBlockEntity.TANKS*(float)SmartItemDrainBlockEntity.CAPACITY),0,1);
        float top=5/16f+(7/16f)*(1-(1-fill)*(1-fill));
        float x=2/16f;
        for(var segment:drain.storage().getTanks()){
            var fluid=segment.getRenderedFluid();float amount=segment.getTotalUnits(partialTicks);
            if(fluid.isEmpty()||amount<1)continue;
            float next=x+(12/16f)*amount/total;
            net.createmod.catnip.platform.NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                x,5/16f,2/16f,next,top,14/16f,buffers,pose,light,false,false);
            x=next;
        }
    }
}
