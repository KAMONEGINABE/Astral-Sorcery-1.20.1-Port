/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/** What is seen around someone who uses a shifting star. */
@OnlyIn(Dist.CLIENT)
public final class ShiftingStarEffects {

    private static final int SWIRL_ARMS = 5;

    private ShiftingStarEffects() {}

    public static void play(@Nonnull LivingEntity entity, @Nullable IMajorConstellation cst, int tick, int total) {
        RandomSource random = entity.getRandom();
        Vec3 center = entity.position().add(0, entity.getBbHeight() / 2, 0);
        if (cst == null) {
            Color color = random.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE;
            EffectHelper.sparkle(center, color, 0.2F + random.nextFloat(), 30)
                    .setMotion(-0.1 + random.nextFloat() * 0.2, 0.01, -0.1 + random.nextFloat() * 0.2);
            return;
        }

        float cycle = (float) (tick % total) / total * 2F * Mth.PI;
        for (int i = 0; i < SWIRL_ARMS; i++) {
            double angle = Math.toRadians(i * 360D / SWIRL_ARMS + Mth.sin(cycle) * 75D);
            Vec3 offset = new Vec3(Math.cos(angle) * 4, 0, Math.sin(angle) * 4);
            Vec3 motion = offset.normalize().scale(-0.1);
            Color color = cst.getConstellationColor();
            if (random.nextInt(4) == 0) {
                color = Color.WHITE;
            } else if (random.nextInt(3) == 0) {
                color = color.brighter();
            }
            EffectHelper.sparkle(center.add(offset), color, 0.25F + random.nextFloat() * 0.4F, 50)
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }
}
