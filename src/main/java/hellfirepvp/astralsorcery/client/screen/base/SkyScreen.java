package hellfirepvp.astralsorcery.client.screen.base;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Draws the sky behind the constellations: black at night, blue at day and grey when it rains. */
@OnlyIn(Dist.CLIENT)
public final class SkyScreen {

    private static final int RAIN_RED = 102;
    private static final int RAIN_GREEN = 114;
    private static final int RAIN_BLUE = 137;

    private SkyScreen() {}

    /** @param brightness fades the sky to black, as when looking at the ground */
    public static void drawSky(GuiGraphics graphics, int left, int top, int right, int bottom,
                               boolean canSeeSky, float brightness, float partialTick) {
        int from = 0;
        int to = 0;
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && canSeeSky && brightness > 1.0E-4) {
            float stars = level.getStarBrightness(partialTick) * 2F;
            float rain = level.getRainLevel(partialTick);
            from = multiply(addRain(gradient(stars, 1F, 0.6F, 0.3F), stars, rain, 1F, 0.6F), brightness);
            to = multiply(addRain(gradient(stars, 0.8F, 0.5F, 0.2F), stars, rain, 0.8F, 0.5F), brightness);
        }
        graphics.fillGradient(left, top, right, bottom, 0xFF000000 | from, 0xFF000000 | to);
    }

    /**
     * @param black above this star brightness the sky is black
     * @param shift from here to black it's a dark blue
     * @param blue  from here to shift it turns lighter, and below it it's as light as at day
     */
    private static int gradient(float stars, float black, float shift, float blue) {
        if (stars >= black) {
            return 0;
        }
        if (stars >= shift) {
            return (int) ((1F - (stars - shift) / (black - shift)) * 170F);
        }
        if (stars >= blue) {
            int green = (int) ((1F - (stars - blue) / (shift - blue)) * 85F);
            return green << 8 | green + 170;
        }
        float day = 1F - stars / blue;
        return (int) (day * 140F) << 16 | 85 + (int) (day * 90F) << 8 | 0xFF;
    }

    private static int addRain(int color, float stars, float rain, float black, float shift) {
        if (stars > black) return color;
        float share = rain * (stars > shift ? 1F - (stars - shift) / (black - shift) : 1F);
        return Mth.lerpInt(share, color >> 16 & 0xFF, RAIN_RED) << 16
                | Mth.lerpInt(share, color >> 8 & 0xFF, RAIN_GREEN) << 8
                | Mth.lerpInt(share, color & 0xFF, RAIN_BLUE);
    }

    private static int multiply(int color, float brightness) {
        return channel(color >> 16, brightness) << 16 | channel(color >> 8, brightness) << 8
                | channel(color, brightness);
    }

    private static int channel(int value, float brightness) {
        return Mth.clamp((int) ((value & 0xFF) * brightness), 0, 255);
    }
}
