package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Component-sensitive fluid icon for native logistics, value boxes and GUI previews. */
public final class FluidStockModel extends BakedModelWrapper<BakedModel> {
    private record Appearance(ResourceLocation sprite, int tint) {}
    private final List<BakedQuad> quads;
    private final ItemOverrides overrides;

    public FluidStockModel(BakedModel original) {
        super(original);
        quads = List.of();
        // Each baked wrapper owns its atlas-dependent cache; resource reload discards it.
        Map<Appearance, BakedModel> variants = new HashMap<>();
        overrides = new ItemOverrides() {
            @Override public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level,
                LivingEntity entity, int seed) {
                var fluid = dev.ccd.content.FluidStockItem.fluid(stack);
                if (fluid.isEmpty()) return FluidStockModel.this;
                var extension = IClientFluidTypeExtensions.of(fluid.getFluid());
                var appearance = new Appearance(extension.getStillTexture(fluid), extension.getTintColor(fluid));
                return variants.computeIfAbsent(appearance, key -> new FluidStockModel(original, key));
            }
        };
    }

    private FluidStockModel(BakedModel original, Appearance appearance) {
        super(original);
        overrides = ItemOverrides.EMPTY;
        quads = new ArrayList<>();
        if (appearance.sprite() == null) return;
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(appearance.sprite());
        int tint = appearance.tint();
        int abgr = 0xff000000 | ((tint & 255) << 16) | (tint & 0xff00) | ((tint >>> 16) & 255);
        for (var quad : original.getQuads(null, null, RandomSource.create(0))) {
            int[] vertices = quad.getVertices().clone();
            var source = quad.getSprite();
            for (int v = 0; v < 4; v++) {
                float u = (BakedQuadHelper.getU(vertices, v) - source.getU0()) / (source.getU1() - source.getU0());
                float w = (BakedQuadHelper.getV(vertices, v) - source.getV0()) / (source.getV1() - source.getV0());
                BakedQuadHelper.setU(vertices, v, sprite.getU(u));
                BakedQuadHelper.setV(vertices, v, sprite.getV(w));
                vertices[v * BakedQuadHelper.VERTEX_STRIDE + BakedQuadHelper.COLOR_OFFSET] = abgr;
            }
            quads.add(new BakedQuad(vertices, -1, quad.getDirection(), sprite, false));
        }
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }
    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
        ModelData data, RenderType type) { return getQuads(state, side, random); }
    @Override public ItemOverrides getOverrides() { return overrides; }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        originalModel.applyTransform(context, pose, leftHand);
        return this;
    }
    @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
}
