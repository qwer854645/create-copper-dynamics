package dev.ccd.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelModel;
import dev.ccd.client.MixedGaugeModels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FactoryPanelModel.class)
abstract class MixedGaugeModelMixin {
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="addPanel")
    private void ccd$fluidMaterial(java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads,BlockState state,
        com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot slot,
        com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelType type,
        com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelState panelState,
        net.minecraft.util.RandomSource random,ModelData data,net.minecraft.client.renderer.RenderType renderType,boolean ponder,
        com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        int start=quads.size();
        original.call(quads,state,slot,type,panelState,random,data,renderType,ponder);
        Integer mask=data.get(MixedGaugeModels.FLUID_MASK);
        if(mask==null||(mask&(1<<slot.ordinal()))==0)return;
        for(int i=start;i<quads.size();i++) {
            var quad=quads.get(i);var source=quad.getSprite();var id=source.contents().name();
            if(!id.getNamespace().equals("create"))continue;
            String name=id.getPath();
            if(!name.equals("block/factory_panel")&&!name.equals("block/factory_panel_packager_mode"))continue;
            var target=net.minecraft.client.Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
                .apply(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ccd","block/fluid_gauge/"+name.substring(6)));
            var vertices=quad.getVertices().clone();
            for(int v=0;v<4;v++) {
                float u=(com.simibubi.create.foundation.model.BakedQuadHelper.getU(vertices,v)-source.getU0())/(source.getU1()-source.getU0());
                float uv=(com.simibubi.create.foundation.model.BakedQuadHelper.getV(vertices,v)-source.getV0())/(source.getV1()-source.getV0());
                com.simibubi.create.foundation.model.BakedQuadHelper.setU(vertices,v,target.getU(u));
                com.simibubi.create.foundation.model.BakedQuadHelper.setV(vertices,v,target.getV(uv));
            }
            quads.set(i,new net.minecraft.client.renderer.block.model.BakedQuad(vertices,quad.getTintIndex(),quad.getDirection(),target,quad.isShade()));
        }
    }
    @Inject(method="gatherModelData",at=@At("RETURN"))
    private void ccd$typedSlots(ModelData.Builder builder,BlockAndTintGetter world,BlockPos pos,BlockState state,
        ModelData data,CallbackInfoReturnable<ModelData.Builder> cir) {
        cir.getReturnValue().with(MixedGaugeModels.FLUID_MASK,MixedGaugeModels.mask(world,pos));
    }
}
