package dev.ccd.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Vector3f;

/** Native fluid immersion callbacks; surface textures and their original colors remain untouched. */
public class ImmersedFluidExtension implements IClientFluidTypeExtensions {
    private static final ResourceLocation UNDERWATER = ResourceLocation.withDefaultNamespace("textures/misc/underwater.png");
    private final ResourceLocation still, flowing;
    private final int color;
    private final float distance, opacity;

    public ImmersedFluidExtension(String still, String flowing, String id) {
        this.still = ResourceLocation.fromNamespaceAndPath("ccd", still);
        this.flowing = ResourceLocation.fromNamespaceAndPath("ccd", flowing);
        var profile = profile(id);
        color = profile.color(); distance = profile.distance(); opacity = profile.opacity();
    }

    private record Profile(int color, float distance, float opacity) {}

    private static Profile profile(String id) {
        return switch (id) {
            case "haunting" -> new Profile(0x37a6bc, 5, .14f);
            case "slime" -> new Profile(0x709b39, 4, .18f);
            case "quicksand" -> new Profile(0xa78b55, 1.5f, .25f);
            case "powder_snow" -> new Profile(0xc7d4dd, 2, .20f);
            case "seething_reagent" -> new Profile(0x305aa6, 1.5f, .22f);
            case "enriching_reagent" -> new Profile(0x126568, 4, .14f);
            case "soul_stripping_reagent" -> new Profile(0x80bebe, 4, .15f);
            case "explosive_slurry" -> new Profile(0x803c2a, 3, .18f);
            case "resonant_solution" -> new Profile(0x885599, 6, .12f);
            case "sculk_suspension" -> new Profile(0x12433e, 2.5f, .20f);
            case "purifying_solution" -> new Profile(0xc5b67c, 8, .08f);
            case "withering_fluid" -> new Profile(0x342a39, 2, .22f);
            case "conduit_energy_fluid" -> new Profile(0x369e96, 10, .08f);
            case "moss_suspension" -> new Profile(0x536e2f, 3, .18f);
            case "tear_solution" -> new Profile(0x694097, 4, .16f);
            case "corrupting_fluid" -> new Profile(0x641f38, 2.5f, .20f);
            case "smoking_fluid" -> new Profile(0x69533f, 3, .18f);
            default -> throw new IllegalArgumentException("Missing CCD immersion profile: " + id);
        };
    }

    @Override public ResourceLocation getStillTexture() { return still; }
    @Override public ResourceLocation getFlowingTexture() { return flowing; }

    /** Blend across the upper quarter-block rather than popping at the liquid surface. */
    private float immersion(Camera camera) {
        var entity = camera.getEntity();
        if (entity == null) return 0;
        var pos = camera.getBlockPosition();
        var state = entity.level().getFluidState(pos);
        if (state.isEmpty() || IClientFluidTypeExtensions.of(state) != this) return 0;
        if (state.getType().isSame(entity.level().getFluidState(pos.above()).getType())) return 1;
        return Mth.clamp((float) (pos.getY() + state.getHeight(entity.level(), pos) - camera.getPosition().y) * 4, 0, 1);
    }

    @Override public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level,
        int renderDistance, float darkenWorldAmount, Vector3f original) {
        if (camera.getEntity().isSpectator() || hasDarkVisionEffect(camera)) return original;
        float brightness = 1 - Mth.clamp(darkenWorldAmount, 0, 1) * .6f;
        return new Vector3f(original).lerp(new Vector3f(red(), green(), blue()).mul(brightness), immersion(camera));
    }

    private boolean hasDarkVisionEffect(Camera camera) {
        return camera.getEntity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
    }

    @Override public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance,
        float partialTick, float nearDistance, float farDistance, FogShape shape) {
        if (camera.getEntity().isSpectator()) return;
        // Read actual shader values: preserve stricter vanilla fog (blindness, darkness, short view distance).
        float far = RenderSystem.getShaderFogEnd();
        float depth = immersion(camera);
        float end = Mth.lerp(depth, far, Math.min(far, distance));
        RenderSystem.setShaderFogEnd(end);
        float start = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Mth.lerp(depth, start, Math.min(start, end * .15f)));
    }

    @Override public void renderOverlay(Minecraft mc, PoseStack pose) {
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || mc.player.isSpectator()) return;
        float alpha = opacity * immersion(mc.gameRenderer.getMainCamera());
        // The native freezing frame remains the sole edge frame for snow.
        if (alpha <= 0) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, UNDERWATER);
            var cameraPos = mc.gameRenderer.getMainCamera().getBlockPosition();
            float light = LightTexture.getBrightness(mc.player.level().dimensionType(), mc.player.level().getMaxLocalRawBrightness(cameraPos));
            RenderSystem.setShaderColor(red() * light, green() * light, blue() * light, alpha);
            float u = -mc.player.getYRot() / 64f, v = mc.player.getXRot() / 64f;
            var matrix = pose.last().pose();
            var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            vertices.addVertex(matrix, -1, -1, -.5f).setUv(4 + u, 4 + v);
            vertices.addVertex(matrix, 1, -1, -.5f).setUv(u, 4 + v);
            vertices.addVertex(matrix, 1, 1, -.5f).setUv(u, v);
            vertices.addVertex(matrix, -1, 1, -.5f).setUv(4 + u, v);
            BufferUploader.drawWithShader(vertices.buildOrThrow());
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
    }

    private float red() { return ((color >> 16) & 255) / 255f; }
    private float green() { return ((color >> 8) & 255) / 255f; }
    private float blue() { return (color & 255) / 255f; }
}
