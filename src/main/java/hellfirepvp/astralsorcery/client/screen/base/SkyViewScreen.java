package hellfirepvp.astralsorcery.client.screen.base;

import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The sky in the direction the player looks, as through the looking glass and the observatory. */
@OnlyIn(Dist.CLIENT)
public abstract class SkyViewScreen extends ConstellationDiscoveryScreen {

    /** How many degrees the view turns while the sky moves by the size of the screen, before the gui scale. */
    private static final float DEGREES_PER_SCREEN = 8F;

    private final List<Point2D.Float> stars = new ArrayList<>();

    protected SkyViewScreen(@Nonnull Component title, int guiHeight, int guiWidth) {
        super(title, guiHeight, guiWidth);
    }

    /** Places stars at random. They move with the sky, but come back at the other side. */
    protected void fillStars(@Nonnull Random random, int count) {
        stars.clear();
        for (int i = 0; i < count; i++) {
            stars.add(new Point2D.Float(random.nextFloat(), random.nextFloat()));
        }
    }

    private static float getPixelsPerDegree(int guiSize) {
        return (float) (guiSize / DEGREES_PER_SCREEN / Minecraft.getInstance().getWindow().getGuiScale());
    }

    /** @param varyingSize whether some of them are smaller than others */
    protected void renderStars(@Nonnull GuiGraphics graphics, @Nonnull LocalPlayer player, @Nonnull Random random,
                               boolean varyingSize, float brightness, float partialTick) {
        float moveX = player.getViewYRot(partialTick) * getPixelsPerDegree(guiWidth);
        float moveY = player.getViewXRot(partialTick) * getPixelsPerDegree(guiHeight);
        RenderingConstellationUtils.renderBackgroundStars(graphics, drawer -> {
            for (Point2D.Float star : stars) {
                float size = varyingSize ? 3F + random.nextFloat() * 3F : 5F;
                float visible = withSkyBrightness(partialTick, starFlicker(random, partialTick)) * brightness;
                drawer.draw(guiLeft + Mth.positiveModulo(star.x * guiWidth + moveX, guiWidth),
                        guiTop + Mth.positiveModulo(star.y * guiHeight + moveY, guiHeight), size, visible);
            }
        });
    }

    /**
     * @param maxDistance the degrees from the middle of the view within which constellations are drawn
     * @param brightness  of a constellation, from its flickering between 0 and 1
     */
    protected void renderConstellations(@Nonnull GuiGraphics graphics, @Nonnull LocalPlayer player,
                                        @Nonnull Random random, float maxDistance, int width, int height,
                                        @Nonnull FloatFunction brightness, float partialTick) {
        for (DisplayedConstellation displayed : getVisibleConstellations()) {
            displayed.getStars().clear();
            if (!(displayed instanceof InDirection inDirection)) continue;
            float yaw = Mth.wrapDegrees(player.getViewYRot(partialTick) - inDirection.yaw);
            float pitch = player.getViewXRot(partialTick) - inDirection.pitch;
            if (Math.abs(yaw) > maxDistance || Math.abs(pitch) > maxDistance) continue;
            float x = guiLeft + Mth.floor(guiWidth * 0.1F) + Mth.floor(yaw * getPixelsPerDegree(guiWidth));
            float y = guiTop + Mth.floor(guiHeight * 0.1F) + Mth.floor(pitch * getPixelsPerDegree(guiHeight));
            displayed.setStars(RenderingConstellationUtils.renderConstellationThroughTelescope(graphics,
                    displayed.getConstellation(), x, y, width, height, 2F,
                    () -> brightness.apply(constellationFlicker(random, partialTick)), displayed.isKnown()));
        }
    }

    @Override
    protected boolean isLookingAround() {
        return true;
    }

    /** The random of this day, or null if there is no sky. */
    @Nullable
    protected static Random getDayRandom() {
        WorldContext context = getContext();
        return context == null ? null : context.getDayRandom();
    }

    @FunctionalInterface
    protected interface FloatFunction {
        float apply(float value);
    }

    /** A constellation the player sees when looking in its direction. */
    public static class InDirection extends DisplayedConstellation {

        private final float yaw;
        private final float pitch;

        public InDirection(@Nonnull IConstellation constellation, float yaw, float pitch) {
            super(constellation);
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public float getYaw() {
            return yaw;
        }

        public float getPitch() {
            return pitch;
        }
    }
}
