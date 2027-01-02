package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityIlluminator;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Effects of the cave illuminator, and of the lights it places. */
@OnlyIn(Dist.CLIENT)
public final class LightEffects {

    private static final int MAX_AGE = 30;

    private LightEffects() {}

    /** The floating light itself. It has no model. */
    public static void playFlareLight(@Nonnull BlockPos pos, @Nonnull DyeColor color, @Nonnull RandomSource random) {
        Vec3 bottom = Vec3.atBottomCenterOf(pos);
        for (int i = 0; i < 2; i++) {
            EffectHelper.sparkle(bottom.add(spread(random, 0.1), 0.2 + spread(random, 0.1), spread(random, 0.1)),
                            ColorUtils.flareColorFromDye(color), 0.4F + random.nextFloat() * 0.1F,
                            50 + random.nextInt(20))
                    .setMotion(0, random.nextFloat() * 0.01, 0)
                    .setAlphaController(fx -> fx.setAlpha(0.35F * (1F - fx.getAgeProgress())));
        }
        if (random.nextBoolean()) {
            EffectHelper.sparkle(bottom.add(spread(random, 0.02), 0.3 + spread(random, 0.1), spread(random, 0.02)),
                            Color.WHITE, 0.15F + random.nextFloat() * 0.1F, 25 + random.nextInt(10))
                    .setMotion(0, random.nextFloat() * 0.01, 0);
        }
    }

    /** The platform that keeps wearers of an Aevitas mantle in the air. It has no model. */
    public static void playVanishing(@Nonnull BlockPos pos, @Nonnull RandomSource random) {
        for (int i = 0; i < 3; i++) {
            if (random.nextFloat() >= 0.07F) continue;
            Vec3 at = Vec3.atCenterOf(pos).add(spread(random, 1), spread(random, 1), spread(random, 1));
            EffectHelper.sparkle(at, random.nextBoolean() ? Color.WHITE : ColorsAS.RITUAL_CONSTELLATION_AEVITAS,
                            0.15F + random.nextFloat() * 0.1F, 40 + random.nextInt(10))
                    .setAlphaController(fx -> fx.setAlpha(1F - Math.abs(fx.getAgeProgress() * 2F - 1F)));
        }
    }

    private static double spread(@Nonnull RandomSource random, double range) {
        return (random.nextDouble() - 0.5) * 2 * range;
    }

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
