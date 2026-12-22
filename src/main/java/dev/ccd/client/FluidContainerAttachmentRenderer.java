package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ccd.content.*;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;

/** Native container connector only; the installed artwork already includes pipe rims. */
public final class FluidContainerAttachmentRenderer {
    private FluidContainerAttachmentRenderer() {}
    public static void render(SmartBlockEntity owner,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var level=owner.getLevel();var state=owner.getBlockState();
        if(level==null||!dev.ccd.CCDFeatures.enabled(state))return;
        for(var side:Direction.values()){
            boolean open;
            if(owner instanceof CopperCollectionGrateBlockEntity grate)open=side==grate.openFluidFace().getOpposite();
            else if(owner instanceof FaucetBlockEntity)open=side==state.getValue(FaucetBlock.FACING).getOpposite();
            else if(owner instanceof FluidTransmitterBlockEntity)open=side.getAxis()==state.getValue(FluidTransmitterBlock.FACING).getAxis();
            else if(owner instanceof TurningSmartPipeBlockEntity)open=TurningSmartPipeBlock.open(state,side);
            else if(owner instanceof FlowMeterBlockEntity){
                var transport=owner.getBehaviour(FluidTransportBehaviour.TYPE);
                open=transport!=null&&transport.canHaveFlowToward(state,side);
            }else open=false;
            if(!open)continue;
            var target=owner.getBlockPos().relative(side);
            if(!level.hasChunkAt(target)||!FluidPropagator.hasFluidCapability(level,target,side.getOpposite()))continue;
            // Match Create's native exception for the hose pulley.
            if(com.simibubi.create.AllBlocks.HOSE_PULLEY.has(level.getBlockState(target)))continue;
            var model=AllPartialModels.PIPE_ATTACHMENTS.get(FluidTransportBehaviour.AttachmentTypes.ComponentPartials.DRAIN).get(side);
            CachedBuffers.partial(model,state).light(light).overlay(overlay)
                .renderInto(pose,buffers.getBuffer(RenderType.cutoutMipped()));
        }
    }
}
