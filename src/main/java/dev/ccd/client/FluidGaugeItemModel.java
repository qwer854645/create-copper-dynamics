package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import dev.ccd.CopperDynamics;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** GUI-only sample component adds a planar icon to the native item's horizontal display face. */
public final class FluidGaugeItemModel extends BakedModelWrapper<BakedModel> {
    private record Appearance(ResourceLocation sprite, int tint) {}
    private final List<BakedQuad> quads;
    private final ItemOverrides overrides;
    private Appearance lastAppearance;
    private BakedModel lastVariant;

    public FluidGaugeItemModel(BakedModel original) {
        super(original);
        quads = null;
        overrides = new ItemOverrides() {
            @Override public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level,
                LivingEntity entity, int seed) {
                var cargo = stack.get(CopperDynamics.FLUID_CARGO.get());
                if (cargo == null) return FluidGaugeItemModel.this;
                var fluid = cargo.fluid();
                var extension = IClientFluidTypeExtensions.of(fluid.getFluid());
                var appearance = new Appearance(extension.getStillTexture(fluid), extension.getTintColor(fluid));
                if (!appearance.equals(lastAppearance)) {
                    lastVariant = new FluidGaugeItemModel(originalModel, appearance);
                    lastAppearance = appearance;
                }
                return lastVariant;
            }
        };
    }

    private FluidGaugeItemModel(BakedModel original, Appearance appearance) {
        super(original);
        overrides = ItemOverrides.EMPTY;
        quads = new ArrayList<>(original.getQuads(null, null, RandomSource.create(0)));
        if (appearance.sprite() == null) return;
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(appearance.sprite());
        // Native factory_gauge/item: panel body X/Z=5..11, front surface Y=2.
        // One-pixel inset on all four sides keeps the copper rim visible. Offset avoids z-fighting.
        var template = quads.stream().filter(q -> q.getDirection() == Direction.UP).findFirst().orElse(null);
        if (template == null) return;
        int[] vertices = template.getVertices().clone();
        float[][] positions = {{6,2.01f,6},{6,2.01f,10},{10,2.01f,10},{10,2.01f,6}};
        float[][] uv = {{1,1},{1,0},{0,0},{0,1}}; // Same 180-degree UV orientation as the native panel.
        int tint = appearance.tint();
        int abgr = 0xff000000 | ((tint & 255) << 16) | (tint & 0xff00) | ((tint >>> 16) & 255);
        for (int v = 0; v < 4; v++) {
            BakedQuadHelper.setXYZ(vertices,v,new Vec3(positions[v][0]/16f,positions[v][1]/16f,positions[v][2]/16f));
            BakedQuadHelper.setU(vertices,v,sprite.getU(uv[v][0]));
            BakedQuadHelper.setV(vertices,v,sprite.getV(uv[v][1]));
            vertices[v * BakedQuadHelper.VERTEX_STRIDE + BakedQuadHelper.COLOR_OFFSET] = abgr;
        }
        quads.add(new BakedQuad(vertices,-1,Direction.UP,sprite,true));
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return quads == null ? originalModel.getQuads(state,side,random) : side == null ? quads : List.of();
    }
    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
        return getQuads(state,side,random);
    }
    @Override public ItemOverrides getOverrides() { return overrides; }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        originalModel.applyTransform(context,pose,leftHand);
        return this;
    }
    @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
}
