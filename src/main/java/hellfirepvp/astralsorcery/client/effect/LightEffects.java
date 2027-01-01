package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.tile.BlockEntityIlluminator;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Effects of the cave illuminator. */
@OnlyIn(Dist.CLIENT)
public final class LightEffects {

    private static final int MAX_AGE = 30;

    private LightEffects() {}

    public static void playIlluminator(@Nonnull BlockEntityIlluminator illuminator, boolean boosted) {
        RandomSource random = RandomSource.create();
        Vec3 center = Vec3.atCenterOf(illuminator.getBlockPos());
        Color color = ColorUtils.flareColorFromDye(illuminator.getColor());
        EffectHelper.sparkle(center, randomShade(random, color), 0.25F, MAX_AGE).setMotion(
                (random.nextFloat() - 0.5) * 0.05, (random.nextFloat() - 0.5) * 0.05,
                (random.nextFloat() - 0.5) * 0.05);
        if (!boosted || illuminator.getTicksExisted() % 4 != 0) {
            return;
        }
        int amount = 20 + random.nextInt(10);
        float radius = 0.8F + random.nextFloat() * 0.1F;
        for (int i = 0; i < amount; i++) {
            float angle = Mth.TWO_PI * i / amount;
            EffectHelper.sparkle(center.add(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius),
                    randomShade(random, color), 0.15F, MAX_AGE)
                    .setMotion(0, (random.nextFloat() - 0.5) * 0.02, 0);
        }
    }

    @Nonnull
    private static Color randomShade(@Nonnull RandomSource random, @Nonnull Color color) {
        return switch (random.nextInt(3)) {
            case 0 -> Color.WHITE;
            case 1 -> color.brighter().brighter();
            default -> color;
        };
    }
}
