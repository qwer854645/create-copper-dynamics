package dev.ccd.client;

import com.simibubi.create.foundation.model.BakedQuadHelper;
import dev.ccd.content.CopperBucketItem;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/** Fluid geometry stays inside the imported glass and follows the stored amount. */
public final class PortableCopperTankModel extends BakedModelWrapper<BakedModel> {
    private final ItemOverrides overrides;
    private final List<BakedQuad> quads;
    private record Appearance(net.minecraft.resources.ResourceLocation sprite,int tint,int amount) {}
    public PortableCopperTankModel(BakedModel original) {
        this(original,CopperBucketItem.CAPACITY);
    }
    public PortableCopperTankModel(BakedModel original,int capacity) {
        super(original);quads=null;
        var variants=new HashMap<Appearance,BakedModel>();
        overrides=new ItemOverrides() {
            @Override public BakedModel resolve(BakedModel model,ItemStack stack,net.minecraft.client.multiplayer.ClientLevel level,net.minecraft.world.entity.LivingEntity entity,int seed) {
                var fluid=CopperBucketItem.contents(stack);
                if(fluid.isEmpty())return PortableCopperTankModel.this;
                var extension=IClientFluidTypeExtensions.of(fluid.getFluid());
                var appearance=new Appearance(extension.getStillTexture(fluid),extension.getTintColor(fluid),Math.min(capacity,fluid.getAmount()));
                return variants.computeIfAbsent(appearance,key->new PortableCopperTankModel(original,key,capacity));
            }
        };
    }
    private PortableCopperTankModel(BakedModel original,Appearance appearance,int capacity) {
        super(original);overrides=ItemOverrides.EMPTY;
        quads=new ArrayList<>(original.getQuads(null,null,RandomSource.create(0)));
        // The imported shell uses cullface on its outer faces. Item rendering requests
        // those six directional lists too; retain them when flattening a filled variant.
        for(var side:Direction.values())
            quads.addAll(original.getQuads(null,side,RandomSource.create(0)));
        if(appearance.sprite()==null)return;
        var sprite=Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(appearance.sprite());
        float low=4.01f,high=low+7.98f*appearance.amount()/capacity;
        var from=new org.joml.Vector3f(3.01f,low,3.01f);var to=new org.joml.Vector3f(12.99f,high,12.99f);
        var bakery=new FaceBakery();
        for(var side:Direction.values()) {
            var face=new BlockElementFace(null,-1,"",new BlockFaceUV(new float[]{0,0,16,16},0));
            var quad=bakery.bakeQuad(from,to,face,sprite,side,net.minecraft.client.resources.model.BlockModelRotation.X0_Y0,null,true);
            int[] vertices=quad.getVertices();int tint=appearance.tint();
            int abgr=(tint&0xff000000)|((tint&255)<<16)|(tint&0xff00)|((tint>>>16)&255);
            for(int v=0;v<4;v++)vertices[v*BakedQuadHelper.VERTEX_STRIDE+BakedQuadHelper.COLOR_OFFSET]=abgr;
            quads.add(quad);
        }
    }
    @Override public ItemOverrides getOverrides(){return overrides;}
    @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random){return quads==null?originalModel.getQuads(state,side,random):side==null?quads:List.of();}
    @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,net.neoforged.neoforge.client.model.data.ModelData data,net.minecraft.client.renderer.RenderType type){return getQuads(state,side,random);}
    @Override public BakedModel applyTransform(ItemDisplayContext context,com.mojang.blaze3d.vertex.PoseStack pose,boolean left){originalModel.applyTransform(context,pose,left);return this;}
    @Override public List<BakedModel> getRenderPasses(ItemStack stack,boolean fabulous){return List.of(this);}
}
