package dev.ccd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import dev.ccd.content.CompositePackageItem;
import dev.ccd.mixin.CanisterPartialModelAccessor;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** One stable random sample per window, shared by ordinary and instanced package rendering. */
public final class BrassBoxModel extends BakedModelWrapper<BakedModel> {
    private record FluidView(ResourceLocation sprite, int tint) {}
    private record Appearance(ResourceLocation item,List<FluidView> fluids) {}
    private record Variant(ResourceLocation key, BakedModel model) {}
    private static final Map<Appearance, ResourceLocation> KEYS = new HashMap<>();
    private static final Map<Appearance, Variant> VARIANTS = new HashMap<>();
    private static final Map<ResourceLocation,BakedModel> SHELLS=new HashMap<>();
    private final List<BakedQuad> quads;
    private final ItemOverrides overrides;

    private BrassBoxModel(BakedModel original) {
        super(original);
        quads = null;
        overrides = new ItemOverrides() {
            @Override public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level,
                LivingEntity entity, int seed) { return variant(stack).model(); }
        };
    }

    private BrassBoxModel(BakedModel original, Appearance appearance) {
        super(original);
        overrides = ItemOverrides.EMPTY;
        quads = new ArrayList<>();
        var minecraft = Minecraft.getInstance();
        for (var quad : original.getQuads(null, null, RandomSource.create(0))) {
            int index = quad.getTintIndex();
            if (index < 0) { quads.add(quad); continue; }
            if(appearance.fluids().isEmpty()) continue;
            var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath("ccd", "item/fluid_canister/fluid"));
            int tint = -1;
            if (!appearance.fluids().isEmpty()) {
                var fluid = appearance.fluids().get(index % appearance.fluids().size());
                sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(fluid.sprite());
                tint = fluid.tint();
            }
            int[] vertices = quad.getVertices().clone();
            for (int v = 0; v < 4; v++) {
                var p = BakedQuadHelper.getXYZ(vertices, v);
                BakedQuadHelper.setU(vertices, v, sprite.getU((float) p.x));
                BakedQuadHelper.setV(vertices, v, sprite.getV(1 - (float) p.y));
                color(vertices, v, tint);
            }
            quads.add(new BakedQuad(vertices, -1, quad.getDirection(), sprite, quad.isShade()));
        }
    }

    private static void color(int[] vertices, int vertex, int tint) {
        vertices[vertex * BakedQuadHelper.VERTEX_STRIDE + BakedQuadHelper.COLOR_OFFSET] =
            0xff000000 | ((tint & 255) << 16) | (tint & 0xff00) | ((tint >>> 16) & 255);
    }

    public static BakedModel install(ResourceLocation item,BakedModel original) {
        SHELLS.put(item,original);
        VARIANTS.clear();
        return new BrassBoxModel(original);
    }

    public static void rebuildTransportVariants() {
        if (!SHELLS.isEmpty()) for (var entry : KEYS.entrySet()) create(entry.getKey(), entry.getValue());
    }
    public static void clearWorldVariants() {
        for (var key : KEYS.values()) {
            AllPartialModels.PACKAGES.remove(key);
            AllPartialModels.PACKAGE_RIGGING.remove(key);
        }
        KEYS.clear(); VARIANTS.clear();
    }

    public static ResourceLocation transportKey(ItemStack stack) {
        var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return !SHELLS.containsKey(item) ? item : variant(stack).key();
    }

    private static Variant variant(ItemStack stack) {
        var fluids = new ArrayList<FluidView>();
        for (var fluid : CompositePackageItem.fluids(stack)) {
            if (fluid.isEmpty()) continue;
            var extension = IClientFluidTypeExtensions.of(fluid.getFluid());
            fluids.add(new FluidView(extension.getStillTexture(fluid), extension.getTintColor(fluid)));
        }
        // Content-derived randomness is stable across frames, render paths and reloads.
        var random = new java.util.Random(31L * fluids.hashCode());
        java.util.Collections.shuffle(fluids, random);
        var appearance = new Appearance(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()),List.copyOf(fluids.subList(0, Math.min(2, fluids.size()))));
        var existing = VARIANTS.get(appearance);
        if (existing != null) return existing;
        var key = KEYS.computeIfAbsent(appearance, ignored -> ResourceLocation.fromNamespaceAndPath("ccd", "brass_box_view/" + KEYS.size()));
        return create(appearance, key);
    }

    private static Variant create(Appearance appearance, ResourceLocation key) {
        var model = new BrassBoxModel(SHELLS.get(appearance.item()), appearance);
        var partial = CanisterPartialModelAccessor.ccd$create(key);
        ((CanisterPartialModelAccessor) (Object) partial).ccd$setModel(model);
        AllPartialModels.PACKAGES.put(key, partial);
        AllPartialModels.PACKAGE_RIGGING.put(key, AllPartialModels.PACKAGE_RIGGING.get(appearance.item()));
        var variant = new Variant(key, model);
        VARIANTS.put(appearance, variant);
        return variant;
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return quads == null ? originalModel.getQuads(state, side, random) : side == null ? quads : List.of();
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
