package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.fluids.tank.FluidTankRenderer;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ccd.content.SmartFluidTankBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Use Create's actual fluid-box renderer; bands are storage proportions, not mixing or density. */
public final class SmartFluidTankRenderer extends FluidTankRenderer {
    private final java.util.Map<SmartFluidTankBlockEntity,TankFluidLevels> levels=new java.util.WeakHashMap<>();
    public SmartFluidTankRenderer(BlockEntityRendererProvider.Context context) { super(context); }
    @Override protected void renderSafe(FluidTankBlockEntity entity, float partialTicks, PoseStack pose,
        MultiBufferSource buffer, int light, int overlay) {
        if (!(entity instanceof SmartFluidTankBlockEntity tank) || !tank.isController() || !tank.hasWindow()) return;
        var view = tank.inventory.snapshot();
        if (view == null) return;
        double denominator = Math.max(view.capacity(), view.amount());
        var boundaries=levels.computeIfAbsent(tank,key->new TankFluidLevels()).update(view.fluids(),denominator,tank.getLevel().getGameTime(),partialTicks);
        float totalHeight = tank.getHeight() - .5f;
        boolean horizontal=tank instanceof dev.ccd.content.HorizontalSmartTankBlockEntity;
        if(horizontal) totalHeight=tank.getWidth()-.5f;
        boolean alongX=horizontal&&tank.getMainConnectionAxis()==net.minecraft.core.Direction.Axis.X;
        boolean alongZ=horizontal&&tank.getMainConnectionAxis()==net.minecraft.core.Direction.Axis.Z;
        float sideInset=1.125f/16;
        float minX=alongX?.25f:sideInset,minZ=alongZ?.25f:sideInset;
        float maxX=(alongX?tank.getHeight():tank.getWidth())-minX;
        float maxZ=(alongZ?tank.getHeight():tank.getWidth())-minZ;
        float bottom = .25f;
        for (int index=0;index<view.fluids().size();index++) {
            var fluid=view.fluids().get(index);
            float top = .25f+totalHeight*boundaries[index];
            if (top - bottom > .00001f) NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                minX, bottom, minZ,maxX,top,maxZ,
                buffer, pose, light, false, true);
            bottom = top;
        }
    }
}
