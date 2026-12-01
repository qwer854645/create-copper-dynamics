package dev.ccd.content;

import com.simibubi.create.content.processing.burner.BlazeBurnerMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.minecraft.client.renderer.MultiBufferSource;

/** Native driver animation owns the head; only the reservoir is added by CCD. */
public final class TankBurnerMovementBehaviour extends BlazeBurnerMovementBehaviour {
    @Override public void renderInContraption(MovementContext context,VirtualRenderWorld world,ContraptionMatrices matrices,MultiBufferSource buffers){
        super.renderInContraption(context,world,matrices,buffers);
        dev.ccd.client.TankBlazeBurnerRenderer.renderMovingTank(context,world,matrices,buffers);
    }
}
