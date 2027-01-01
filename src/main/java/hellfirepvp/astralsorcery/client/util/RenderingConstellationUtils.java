/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import hellfirepvp.astralsorcery.client.constellation.ConstellationBackgroundInfo;
import hellfirepvp.astralsorcery.client.constellation.ConstellationRenderInfos;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.star.StarConnection;
import hellfirepvp.astralsorcery.common.constellation.star.StarLocation;
import hellfirepvp.astralsorcery.common.constellation.world.ActiveCelestialsHandler;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.awt.Point;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Draws constellations: in GUIs, lying in the world and in the sky.
 * Each consists of an optional background picture (disabled by default to match 1.16.5),
 * the lines between its stars, and the stars.
 */
@OnlyIn(Dist.CLIENT)
public final class RenderingConstellationUtils {

    /** Cells of the drawn area. The stars of a constellation are on 1 to 31 of them. */
    private static final float GRID = 32F;
    /** Below it, the sky is too bright to see constellations. */
    private static final float MIN_STAR_BRIGHTNESS = 0.23F;
    private static final float PICTURE_ALPHA = 0.6F;

    private RenderingConstellationUtils() {}

    /**
     * @param lineBreadth half the width of the lines
     * @param brightness  asked anew for each star and line, so they can flicker on their own
     */
    public static void renderConstellationIntoGUI(@Nonnull GuiGraphics graphics, @Nonnull Color color,
                                                  @Nonnull IConstellation cst,
                                                  float x, float y, float width, float height,
                                                  float lineBreadth, @Nonnull Supplier<Float> brightness) {
        graphics.flush();
        Matrix4f matrix = graphics.pose().last().pose();
        Vector3 origin = new Vector3(x, y, 0);
        Vector3 cellU = new Vector3(width / GRID, 0, 0);
        Vector3 cellV = new Vector3(0, height / GRID, 0);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawPicture(matrix, color, cst, origin, cellU, cellV, brightness);
        draw(RenderTypesAS.TEX_CONSTELLATION_CONNECTION, buf -> {
            for (int i = 0; i < 2; i++) {
                for (StarConnection connection : cst.getStarConnections()) {
                    Vector3 from = at(origin, cellU, cellV, connection.from.x, connection.from.y);
                    Vector3 to = at(origin, cellU, cellV, connection.to.x, connection.to.y);
                    drawLine(buf, matrix, color, from, to, new Vector3(0, 0, 1), lineBreadth, alpha(brightness.get()));
                }
            }
        });
        draw(RenderTypesAS.TEX_CONSTELLATION_STAR, buf -> {
            for (StarLocation star : cst.getStars()) {
                drawStar(buf, matrix, color, at(origin, cellU, cellV, star.x - 1, star.y - 1), cellU, cellV,
                        alpha(brightness.get() * 1.2F));
            }
        });
        RenderSystem.disableBlend();
    }

    /**
     * Draws a constellation as it is seen through a telescope. As long as the player doesn't know it, there are only
     * its stars, and they are white.
     *
     * @return where the stars are on the screen
     */
    @Nonnull
    public static Map<StarLocation, Rectangle2D.Float> renderConstellationThroughTelescope(
            @Nonnull GuiGraphics graphics, @Nonnull IConstellation cst, float x, float y, float width, float height,
            float lineBreadth, @Nonnull Supplier<Float> brightness, boolean isKnown) {
        ClientLevel level = Minecraft.getInstance().level;
        float night = level == null ? 1F : level.getStarBrightness(1F);
        if (night <= MIN_STAR_BRIGHTNESS) return Map.of();
        Supplier<Float> skyBrightness = () -> brightness.get() * night * 2F;
        float cellWidth = width / GRID;
        float cellHeight = height / GRID;
        if (isKnown) {
            renderConstellationIntoGUI(graphics, cst.getTierRenderColor(), cst, x, y, width, height, lineBreadth,
                    skyBrightness);
        } else {
            graphics.flush();
            Matrix4f matrix = graphics.pose().last().pose();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            draw(RenderTypesAS.TEX_CONSTELLATION_STAR, buf -> {
                for (StarLocation star : cst.getStars()) {
                    int white = alpha(skyBrightness.get());
                    drawStar(buf, matrix, new Color(white, white, white),
                            new Vector3(x + (star.x - 1) * cellWidth, y + (star.y - 1) * cellHeight, 0),
                            new Vector3(cellWidth, 0, 0), new Vector3(0, cellHeight, 0),
                            Math.min(255, (int) (white * 1.2F)));
                }
            });
            RenderSystem.disableBlend();
        }
        Map<StarLocation, Rectangle2D.Float> places = new HashMap<>();
        for (StarLocation star : cst.getStars()) {
            places.put(star, new Rectangle2D.Float(x + (star.x - 1) * cellWidth, y + (star.y - 1) * cellHeight,
                    cellWidth * 2, cellHeight * 2));
        }
        return places;
    }

    /** Draws lines as those of constellations, for example while the player draws them. */
    public static void renderLines(@Nonnull GuiGraphics graphics, @Nonnull Consumer<LineDrawer> lines) {
        graphics.flush();
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        draw(RenderTypesAS.TEX_CONSTELLATION_CONNECTION, buf -> lines.accept((from, to, breadth, brightness) -> {
            int white = alpha(brightness);
            drawLine(buf, matrix, new Color(white, white, white), new Vector3(from.x, from.y, 0),
                    new Vector3(to.x, to.y, 0), new Vector3(0, 0, 1), breadth, white);
        }));
        RenderSystem.disableBlend();
    }

    /** Draws the small stars between the constellations. */
    public static void renderBackgroundStars(@Nonnull GuiGraphics graphics, @Nonnull Consumer<StarDrawer> stars) {
        graphics.flush();
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        draw(RenderTypesAS.TEX_CONSTELLATION_STAR, buf -> stars.accept((x, y, size, brightness) ->
                renderStar(buf, matrix, x + size / 2F, y + size / 2F, size, brightness, brightness, brightness,
                        brightness)));
        RenderSystem.disableBlend();
    }

    @FunctionalInterface
    public interface LineDrawer {
        void draw(Point from, Point to, float breadth, float brightness);
    }

    @FunctionalInterface
    public interface StarDrawer {
        void draw(float x, float y, float size, float brightness);
    }

    /** Draws a constellation at its place in the sky. Expects additive blending. */
    public static void renderConstellationSky(@Nonnull PoseStack poseStack, @Nonnull IConstellation cst,
                                              @Nonnull ActiveCelestialsHandler.RenderPosition position,
                                              @Nonnull Supplier<Float> brightness) {
        Matrix4f matrix = poseStack.last().pose();
        Color color = cst.getTierRenderColor();
        Vector3 cellU = position.incU.clone().subtract(position.offset).divide(31.0);
        Vector3 cellV = position.incV.clone().subtract(position.offset).divide(31.0);
        Vector3 origin = at(position.offset, cellU, cellV, 1, 1);
        Vector3 towardsViewer = cellU.clone().crossProduct(cellV).normalize();

        drawPicture(matrix, color, cst, origin, cellU, cellV, brightness);
        draw(RenderTypesAS.TEX_CONSTELLATION_CONNECTION, buf -> {
            for (int i = 0; i < 2; i++) {
                for (StarConnection connection : cst.getStarConnections()) {
                    Vector3 from = at(origin, cellU, cellV, connection.from.x, connection.from.y);
                    Vector3 to = at(origin, cellU, cellV, connection.to.x, connection.to.y);
                    drawLine(buf, matrix, color, from, to, towardsViewer, (float) cellU.length(),
                            alpha(brightness.get()));
                }
            }
        });
        draw(RenderTypesAS.TEX_CONSTELLATION_STAR, buf -> {
            for (StarLocation star : cst.getStars()) {
                drawStar(buf, matrix, color, at(origin, cellU, cellV, star.x - 1, star.y - 1), cellU, cellV,
                        alpha(brightness.get()));
            }
        });
    }

    /**
     * Draws a constellation lying on the ground.
     *
     * @param center the middle of the constellation
     * @param size   its width in blocks
     * @param line   the width of the lines, in cells
     */
    public static void renderConstellationIntoWorldFlat(@Nonnull PoseStack poseStack,
                                                        @Nonnull MultiBufferSource buffers, @Nonnull Color color,
                                                        @Nonnull IConstellation cst, @Nonnull Vector3 center,
                                                        float size, float line, float brightness) {
        Matrix4f matrix = poseStack.last().pose();
        float cell = size / GRID;
        Vector3 cellU = new Vector3(cell, 0, 0);
        Vector3 cellV = new Vector3(0, 0, cell);
        Vector3 origin = center.clone().add(-15.5 * cell, 0, -15.5 * cell);

        ConstellationBackgroundInfo background = ConstellationRenderInfos.getBackgroundRenderInfo(cst);
        if (background != null) {
            drawQuad(buffers.getBuffer(background.getRenderType()), matrix, color, origin.clone().addY(0.005),
                    cellU.clone().multiply(GRID), cellV.clone().multiply(GRID), alpha(brightness * 0.5F));
        }
        VertexConsumer lines = buffers.getBuffer(RenderTypesAS.CONSTELLATION_WORLD_CONNECTION);
        double height = 0;
        for (StarConnection connection : cst.getStarConnections()) {
            height += 0.001; // Crossing lines would flicker
            Vector3 raised = origin.clone().addY(height);
            drawLine(lines, matrix, color, at(raised, cellU, cellV, connection.from.x, connection.from.y),
                    at(raised, cellU, cellV, connection.to.x, connection.to.y), new Vector3(0, 1, 0),
                    line * cell / 2F, alpha(brightness * 0.8F));
        }
        VertexConsumer stars = buffers.getBuffer(RenderTypesAS.CONSTELLATION_WORLD_STAR);
        Vector3 raised = origin.clone().addY(height + 0.005);
        for (StarLocation star : cst.getStars()) {
            drawStar(stars, matrix, color, at(raised, cellU, cellV, star.x - 1, star.y - 1), cellU, cellV,
                    alpha(brightness));
        }
    }

    // --- Flickering -----------------------------------------------------------------------------

    public static float stdFlicker(long time, float partialTicks, int divisor) {
        return flickerSin(time, partialTicks, divisor, 2F, 0.5F);
    }

    /** Between 0.125 and 0.625; higher divisors are slower. */
    public static float conCFlicker(long time, float partialTicks, int divisor) {
        return flickerSin(time, partialTicks, divisor, 4F, 0.375F);
    }

    private static float flickerSin(long time, float partialTicks, int divisor, float div, float move) {
        int halfDay = CommonConfig.CONFIG.dayLength.get() / 2;
        return Mth.sin((time % halfDay + partialTicks) / divisor) / div + move;
    }

    // --- Parts ----------------------------------------------------------------------------------

    /** Draws a single star around the given point. */
    public static void renderStar(@Nonnull VertexConsumer buf, @Nonnull Matrix4f matrix, float x, float y, float size,
                                  float r, float g, float b, float a) {
        float half = size / 2F;
        RenderingUtils.vertex(buf, matrix, x - half, y + half, 0, r, g, b, a, 0, 1);
        RenderingUtils.vertex(buf, matrix, x + half, y + half, 0, r, g, b, a, 1, 1);
        RenderingUtils.vertex(buf, matrix, x + half, y - half, 0, r, g, b, a, 1, 0);
        RenderingUtils.vertex(buf, matrix, x - half, y - half, 0, r, g, b, a, 0, 0);
    }

    private static void drawPicture(Matrix4f matrix, Color color, IConstellation cst, Vector3 origin,
                                    Vector3 cellU, Vector3 cellV, Supplier<Float> brightness) {
        ConstellationBackgroundInfo background = ConstellationRenderInfos.getBackgroundRenderInfo(cst);
        if (background == null) return;
        draw(background.getBackgroundTexture().getKey(), buf -> drawQuad(buf, matrix, color, origin,
                cellU.clone().multiply(GRID), cellV.clone().multiply(GRID), alpha(brightness.get() * PICTURE_ALPHA)));
    }

    /** @param corner a cell before the star's, as stars reach one cell to each side */
    private static void drawStar(VertexConsumer buf, Matrix4f matrix, Color color, Vector3 corner,
                                 Vector3 cellU, Vector3 cellV, int alpha) {
        drawQuad(buf, matrix, color, corner, cellU.clone().multiply(2), cellV.clone().multiply(2), alpha);
    }

    private static void drawLine(VertexConsumer buf, Matrix4f matrix, Color color, Vector3 from, Vector3 to,
                                 Vector3 normal, float breadth, int alpha) {
        Vector3 direction = to.clone().subtract(from);
        Vector3 side = direction.clone().crossProduct(normal).normalize().multiply(breadth);
        drawQuad(buf, matrix, color, from.clone().add(side), direction, side.clone().multiply(-2), alpha);
    }

    private static void drawQuad(VertexConsumer buf, Matrix4f matrix, Color color, Vector3 corner,
                                 Vector3 sideU, Vector3 sideV, int alpha) {
        for (int i = 0; i < 4; i++) {
            int u = (i + 1 & 2) >> 1;
            int v = (i + 2 & 2) >> 1;
            Vector3 pos = at(corner, sideU, sideV, u, v);
            buf.vertex(matrix, (float) pos.getX(), (float) pos.getY(), (float) pos.getZ())
                    .color(color.getRed(), color.getGreen(), color.getBlue(), alpha)
                    .uv(u, v)
                    .endVertex();
        }
    }

    private static Vector3 at(Vector3 origin, Vector3 stepU, Vector3 stepV, double u, double v) {
        return origin.clone().add(stepU.clone().multiply(u)).add(stepV.clone().multiply(v));
    }

    private static int alpha(float brightness) {
        return Mth.clamp((int) (brightness * 255F), 0, 255);
    }

    private static void draw(ResourceLocation texture, Consumer<BufferBuilder> drawer) {
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.disableCull();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buf = tesselator.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        drawer.accept(buf);
        tesselator.end();
        RenderSystem.enableCull();
    }
}
