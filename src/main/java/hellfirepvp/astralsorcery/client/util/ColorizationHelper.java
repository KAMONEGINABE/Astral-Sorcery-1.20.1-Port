package hellfirepvp.astralsorcery.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Finds the color that an item mostly has. */
@OnlyIn(Dist.CLIENT)
public final class ColorizationHelper {

    private static final int MIN_ALPHA = 125;
    private static final int WHITE = 250;
    private static final int SHADES = 5;

    /** Reloading the resources replaces all sprites, which also clears this. */
    private static final Map<TextureAtlasSprite, Optional<Color>> COLORS = new WeakHashMap<>();

    private ColorizationHelper() {}

    @Nonnull
    public static Optional<Color> getColor(@Nonnull ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();

        Minecraft mc = Minecraft.getInstance();
        TextureAtlasSprite sprite = mc.getItemRenderer().getModel(stack, mc.level, null, 0).getParticleIcon();
        int tint = mc.getItemColors().getColor(stack, 0);
        return COLORS.computeIfAbsent(sprite, ColorizationHelper::getDominantColor).map(color -> new Color(
                color.getRed() * FastColor.ARGB32.red(tint) / 255,
                color.getGreen() * FastColor.ARGB32.green(tint) / 255,
                color.getBlue() * FastColor.ARGB32.blue(tint) / 255));
    }

    /** Groups the visible pixels by similar colors and returns the average of the largest group. */
    @Nonnull
    private static Optional<Color> getDominantColor(@Nonnull TextureAtlasSprite sprite) {
        Map<Integer, int[]> groups = new HashMap<>();
        int[] largest = null;
        SpriteContents contents = sprite.contents();
        for (int x = 0; x < contents.width(); x++) {
            for (int y = 0; y < contents.height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                int red = FastColor.ABGR32.red(pixel);
                int green = FastColor.ABGR32.green(pixel);
                int blue = FastColor.ABGR32.blue(pixel);
                if (FastColor.ABGR32.alpha(pixel) < MIN_ALPHA || Math.min(red, Math.min(green, blue)) > WHITE) {
                    continue;
                }
                int[] group = groups.computeIfAbsent(red / (256 / SHADES + 1) * SHADES * SHADES
                        + green / (256 / SHADES + 1) * SHADES + blue / (256 / SHADES + 1), key -> new int[4]);
                group[0] += red;
                group[1] += green;
                group[2] += blue;
                group[3]++;
                if (largest == null || group[3] > largest[3]) {
                    largest = group;
                }
            }
        }
        return largest == null ? Optional.empty() : Optional.of(new Color(
                largest[0] / largest[3], largest[1] / largest[3], largest[2] / largest[3]));
    }
}
