/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.constellation.world.event.LunarEclipse;
import hellfirepvp.astralsorcery.common.constellation.world.event.SolarEclipse;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Renders the sky instead of the game: flickering stars, and a sun and a moon that show eclipses.
 * {@link AstralSkyRenderer} adds the constellations.
 */
@OnlyIn(Dist.CLIENT)
public final class AstralSky {

    private static final ResourceLocation TEX_SUN = new ResourceLocation("textures/environment/sun.png");
    private static final ResourceLocation TEX_MOON = new ResourceLocation("textures/environment/moon_phases.png");
    private static final ResourceLocation TEX_ECLIPSE = AstralSorcery.key("textures/environment/solar_eclipse.png");
    private static final ResourceLocation[] TEX_STARS = {
            AstralSorcery.key("textures/environment/star_1.png"), AstralSorcery.key("textures/environment/star_2.png")};
    private static final int ECLIPSE_FRAMES = 7;
    private static final int STAR_LISTS = 20;
    private static final float SUN_SIZE = 30F;
    private static final float MOON_SIZE = 20F;
    private static final Random RAND = new Random();

    private static final List<StarList> STARS = new ArrayList<>();
    @Nullable
    private static VertexBuffer sky;
    @Nullable
    private static VertexBuffer horizon;

    private AstralSky() {}

    /** @return 1 without a solar eclipse, down to 0.05 in the middle of one */
    public static float getEclipseBrightness(@Nonnull ClientLevel level) {
        WorldContext ctx = SkyHandler.getContext(level);
        if (ctx == null || !ctx.getCelestialEventHandler().getSolarEclipse().isActiveNow()) {
            return 1F;
        }
        return 0.05F + ctx.getCelestialEventHandler().getSolarEclipsePercent() * 0.95F;
    }

    public static void render(@Nonnull ClientLevel level, @Nonnull PoseStack poseStack, @Nonnull Matrix4f projection,
                              float partialTick, @Nonnull Camera camera, @Nonnull Runnable skyFog) {
        if (sky == null || horizon == null) {
            sky = upload(DefaultVertexFormat.POSITION, buffer -> buildPlane(buffer, 16F, false));
            horizon = upload(DefaultVertexFormat.POSITION, buffer -> buildPlane(buffer, -16F, true));
            for (int i = 0; i < STAR_LISTS; i++) {
                STARS.add(new StarList(upload(DefaultVertexFormat.POSITION_TEX, buffer -> buildStars(buffer,
                        60 + RAND.nextInt(60), 1.1F + RAND.nextFloat() * 0.3F)),
                        TEX_STARS[i % TEX_STARS.length], 12 + RAND.nextInt(5)));
            }
        }

        Vec3 color = level.getSkyColor(camera.getPosition(), partialTick).scale(getEclipseBrightness(level));
        FogRenderer.levelFogColor();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor((float) color.x, (float) color.y, (float) color.z, 1F);
        draw(sky, poseStack, projection, GameRenderer.getPositionShader());

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        float[] sunrise = level.effects().getSunriseColor(level.getTimeOfDay(partialTick), partialTick);
        if (sunrise != null) {
            renderSunrise(level, poseStack, sunrise, partialTick);
        }

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90F));
        poseStack.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360F));
        float rain = 1F - level.getRainLevel(partialTick);
        renderSun(level, poseStack, rain);
        renderMoon(level, poseStack, rain);
        float starBrightness = level.getStarBrightness(partialTick) * rain;
        if (starBrightness > 0F) {
            FogRenderer.setupNoFog();
            for (StarList list : STARS) {
                float flicker = RenderingConstellationUtils.stdFlicker(ClientScheduler.getClientTick(), partialTick,
                        list.flickerSpeed());
                RenderSystem.setShaderColor(starBrightness, starBrightness, starBrightness, flicker * starBrightness);
                RenderSystem.setShaderTexture(0, list.texture());
                draw(list.buffer(), poseStack, projection, GameRenderer.getPositionTexShader());
            }
            skyFog.run();
        }
        poseStack.popPose();

        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        if (camera.getEntity().getEyePosition(partialTick).y < level.getLevelData().getHorizonHeight(level)) {
            RenderSystem.setShaderColor(0F, 0F, 0F, 1F);
            poseStack.pushPose();
            poseStack.translate(0F, 12F, 0F);
            draw(horizon, poseStack, projection, GameRenderer.getPositionShader());
            poseStack.popPose();
        }
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.depthMask(true);
    }

    private static void renderSun(@Nonnull ClientLevel level, @Nonnull PoseStack poseStack, float alpha) {
        RenderSystem.setShaderColor(1F, 1F, 1F, alpha);
        WorldContext ctx = SkyHandler.getContext(level);
        if (ctx == null || !ctx.getCelestialEventHandler().getSolarEclipse().isActiveNow()) {
            renderQuad(poseStack, TEX_SUN, 100F, SUN_SIZE, 0F, 0F, 1F, 1F);
            return;
        }
        SolarEclipse eclipse = ctx.getCelestialEventHandler().getSolarEclipse();
        float frameTicks = eclipse.getEventDuration() / (float) ECLIPSE_FRAMES;
        int frame = Mth.clamp(Mth.ceil(eclipse.getEffectTick(0F) / frameTicks) - 1, 0, ECLIPSE_FRAMES - 1);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90F));
        renderQuad(poseStack, TEX_ECLIPSE, 100F, SUN_SIZE,
                frame / (float) ECLIPSE_FRAMES, 0F, (frame + 1F) / ECLIPSE_FRAMES, 1F);
        poseStack.popPose();
    }

    private static void renderMoon(@Nonnull ClientLevel level, @Nonnull PoseStack poseStack, float alpha) {
        float white = 1F;
        WorldContext ctx = SkyHandler.getContext(level);
        if (ctx != null && ctx.getCelestialEventHandler().getLunarEclipse().isActiveNow()) {
            LunarEclipse eclipse = ctx.getCelestialEventHandler().getLunarEclipse();
            float half = eclipse.getEventDuration() / 2F;
            white = 0.4F + 0.6F * Math.abs(eclipse.getEffectTick(0F) - half) / half;
        }
        RenderSystem.setShaderColor(1F, white, white, alpha);
        float u = level.getMoonPhase() % 4 / 4F;
        float v = level.getMoonPhase() / 4 % 2 / 2F;
        renderQuad(poseStack, TEX_MOON, -100F, MOON_SIZE, u + 0.25F, v + 0.5F, u, v);
    }

    /** @param y above the player for the sun, below for the moon, which is seen from its other side */
    private static void renderQuad(@Nonnull PoseStack poseStack, @Nonnull ResourceLocation texture, float y, float size,
                                   float minU, float minV, float maxU, float maxV) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        Matrix4f matrix = poseStack.last().pose();
        float z = y > 0F ? size : -size;
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -size, y, -z).uv(minU, minV).endVertex();
        buffer.vertex(matrix, size, y, -z).uv(maxU, minV).endVertex();
        buffer.vertex(matrix, size, y, z).uv(maxU, maxV).endVertex();
        buffer.vertex(matrix, -size, y, z).uv(minU, maxV).endVertex();
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void renderSunrise(@Nonnull ClientLevel level, @Nonnull PoseStack poseStack, @Nonnull float[] color,
                                      float partialTick) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(90F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(level.getSunAngle(partialTick)) < 0F ? 180F : 0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90F));
        Matrix4f matrix = poseStack.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(matrix, 0F, 100F, 0F).color(color[0], color[1], color[2], color[3]).endVertex();
        for (int i = 0; i <= 16; i++) {
            float angle = i * Mth.TWO_PI / 16F;
            buffer.vertex(matrix, Mth.sin(angle) * 120F, Mth.cos(angle) * 120F, -Mth.cos(angle) * 40F * color[3])
                    .color(color[0], color[1], color[2], 0F).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        poseStack.popPose();
    }

    private static void draw(@Nonnull VertexBuffer buffer, @Nonnull PoseStack poseStack, @Nonnull Matrix4f projection,
                             @Nullable ShaderInstance shader) {
        if (shader == null) return;
        buffer.bind();
        buffer.drawWithShader(poseStack.last().pose(), projection, shader);
        VertexBuffer.unbind();
    }

    @Nonnull
    private static VertexBuffer upload(@Nonnull VertexFormat format, @Nonnull Consumer<BufferBuilder> builder) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, format);
        builder.accept(buffer);
        VertexBuffer result = new VertexBuffer(VertexBuffer.Usage.STATIC);
        result.bind();
        result.upload(buffer.end());
        VertexBuffer.unbind();
        return result;
    }

    private static void buildPlane(@Nonnull BufferBuilder buffer, float y, boolean flip) {
        int scale = 64;
        int width = 6 * scale;
        for (int x = -width; x <= width; x += scale) {
            for (int z = -width; z <= width; z += scale) {
                float x0 = flip ? x + scale : x;
                float x1 = flip ? x : x + scale;
                buffer.vertex(x0, y, z).endVertex();
                buffer.vertex(x1, y, z).endVertex();
                buffer.vertex(x1, y, z + scale).endVertex();
                buffer.vertex(x0, y, z + scale).endVertex();
            }
        }
    }

    private static void buildStars(@Nonnull BufferBuilder buffer, int amount, float sizeMultiplier) {
        for (int i = 0; i < amount; i++) {
            double x = RAND.nextFloat() * 2F - 1F;
            double y = RAND.nextFloat() * 2F - 1F;
            double z = RAND.nextFloat() * 2F - 1F;
            double halfSize = 0.15F + RAND.nextFloat() * 0.2F;
            double length = Math.sqrt(x * x + y * y + z * z);
            if (length >= 1 || length <= 0.1) continue;
            x /= length;
            y /= length;
            z /= length;
            double yaw = Math.atan2(x, z);
            double pitch = Math.atan2(Math.sqrt(x * x + z * z), y);
            double roll = RAND.nextDouble() * Math.PI * 2;
            // Stretches the star by a different amount for each rotation
            double stretch = Math.sin(roll) * 2 * sizeMultiplier;
            for (int corner = 0; corner < 4; corner++) {
                double cornerX = ((corner & 2) - 1) * halfSize;
                double cornerY = ((corner + 1 & 2) - 1) * halfSize;
                double offsetX = cornerX * Math.cos(roll) - cornerY * stretch;
                double offsetY = cornerY * Math.cos(roll) + cornerX * stretch;
                double outward = -offsetX * Math.cos(pitch);
                buffer.vertex(x * 100 + outward * Math.sin(yaw) - offsetY * Math.cos(yaw),
                                y * 100 + offsetX * Math.sin(pitch),
                                z * 100 + offsetY * Math.sin(yaw) + outward * Math.cos(yaw))
                        .uv((corner + 1 & 2) >> 1, (corner + 2 & 2) >> 1).endVertex();
            }
        }
    }

    private record StarList(@Nonnull VertexBuffer buffer, @Nonnull ResourceLocation texture, int flickerSpeed) {}
}
