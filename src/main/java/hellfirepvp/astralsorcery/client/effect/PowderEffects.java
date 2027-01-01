package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.common.entity.EntityIlluminationSpark;
import hellfirepvp.astralsorcery.common.entity.EntityNocturnalSpark;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.client.renderer.RenderType;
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
        playFlying(spark, ILLUMINATION_COLORS, false);
    }

    public static void playNocturnalSpark(@Nonnull EntityNocturnalSpark spark) {
        if (!spark.isSpawning()) {
            playFlying(spark, NOCTURNAL_COLORS, true);
            return;
        }
        RandomSource random = spark.level().getRandom();
        for (int i = 0; i < 15; i++) {
            Vec3 pos = spark.position().add(randomOffset(random, 2 + random.nextInt(4))).add(0, 1, 0);
            Color color = random.nextInt(5) == 0 ? randomOf(random, NOCTURNAL_COLORS) : Color.BLACK;
            spawn(pos, color, 4F, true)
                    .setAlphaController(fx -> fx.setAlpha(0.7F * (1F - Math.abs(1F - 2F * fx.getAgeProgress()))));
        }
    }

    private static void playFlying(@Nonnull Entity spark, @Nonnull Color[] colors, boolean dark) {
        RandomSource random = spark.level().getRandom();
        for (int i = 0; i < 6; i++) {
            Vec3 motion = randomOffset(random, 0.04);
            spawn(spark.position(), randomOf(random, colors), 0.25F, dark).setMotion(motion.x, motion.y, motion.z);
        }
        spawn(spark.position(), randomOf(random, colors), 0.6F, dark);
        spawn(spark.position().add(spark.getDeltaMovement().scale(0.5)), randomOf(random, colors), 0.6F, dark);
    }

    @Nonnull
    private static EntityVisualFX spawn(@Nonnull Vec3 pos, @Nonnull Color color, float scale, boolean dark) {
        if (!dark) {
            return EffectHelper.sparkle(pos, color, scale, MAX_AGE);
        }
        FXParticle particle = new DarkParticle(pos);
        EffectProperties.create().setColor(color).setScale(scale).setMaxAge(MAX_AGE).setAlphaFadeOut()
                .applyTo(particle);
        return EffectManager.getInstance().spawn(particle);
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

    /** Darkens what is behind it, while normal particles only add light. */
    private static final class DarkParticle extends FXParticle {

        private DarkParticle(@Nonnull Vec3 pos) {
            super(pos.x, pos.y, pos.z);
        }

        @Nonnull
        @Override
        public RenderType getRenderType() {
            return RenderTypesAS.EFFECT_FX_DARK_PARTICLE;
        }
    }
}
