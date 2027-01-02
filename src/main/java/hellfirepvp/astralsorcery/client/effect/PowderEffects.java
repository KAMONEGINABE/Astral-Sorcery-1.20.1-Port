package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.entity.EntityIlluminationSpark;
import hellfirepvp.astralsorcery.common.entity.EntityNocturnalSpark;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** What thrown illumination powder and nocturnal powder look like. */
@OnlyIn(Dist.CLIENT)
public final class PowderEffects {

    private static final int MAX_AGE = 30;

    private static final Color[] ILLUMINATION_COLORS = {
            ColorsAS.ILLUMINATION_POWDER_1, ColorsAS.ILLUMINATION_POWDER_2, ColorsAS.ILLUMINATION_POWDER_3
    };
    private static final Color[] NOCTURNAL_COLORS = {
            ColorsAS.NOCTURNAL_POWDER_1, ColorsAS.NOCTURNAL_POWDER_2, ColorsAS.NOCTURNAL_POWDER_3
    };

    private PowderEffects() {}

    public static void playIlluminationSpark(@Nonnull EntityIlluminationSpark spark) {
        playFlying(spark, ILLUMINATION_COLORS);
    }

    public static void playNocturnalSpark(@Nonnull EntityNocturnalSpark spark) {
        if (!spark.isSpawning()) {
            playFlying(spark, NOCTURNAL_COLORS);
            return;
        }
        RandomSource random = spark.level().getRandom();
        for (int i = 0; i < 15; i++) {
            Vec3 pos = spark.position().add(randomOffset(random, 2 + random.nextInt(4))).add(0, 1, 0);
            Color color = random.nextInt(5) == 0 ? randomOf(random, NOCTURNAL_COLORS) : Color.BLACK;
            EffectHelper.sparkle(pos, color, 4F, MAX_AGE)
                    .setAlphaController(fx -> fx.setAlpha(0.7F * (1F - Math.abs(1F - 2F * fx.getAgeProgress()))));
        }
    }

    private static void playFlying(@Nonnull Entity spark, @Nonnull Color[] colors) {
        RandomSource random = spark.level().getRandom();
        for (int i = 0; i < 6; i++) {
            Vec3 motion = randomOffset(random, 0.04);
            EffectHelper.sparkle(spark.position(), randomOf(random, colors), 0.25F, MAX_AGE)
                    .setMotion(motion.x, motion.y, motion.z);
        }
        EffectHelper.sparkle(spark.position(), randomOf(random, colors), 0.6F, MAX_AGE);
        EffectHelper.sparkle(spark.position().add(spark.getDeltaMovement().scale(0.5)),
                randomOf(random, colors), 0.6F, MAX_AGE);
    }

    @Nonnull
    private static Color randomOf(@Nonnull RandomSource random, @Nonnull Color[] colors) {
        return colors[random.nextInt(colors.length)];
    }

    @Nonnull
    private static Vec3 randomOffset(@Nonnull RandomSource random, double range) {
        return new Vec3((random.nextDouble() - 0.5) * 2 * range, (random.nextDouble() - 0.5) * 2 * range,
                (random.nextDouble() - 0.5) * 2 * range);
    }
}
