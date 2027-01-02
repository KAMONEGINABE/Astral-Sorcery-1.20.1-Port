package hellfirepvp.astralsorcery.client.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Particles around items that change in liquid starlight. */
@OnlyIn(Dist.CLIENT)
public final class StarlightCraftingEffects {

    private static final RandomSource RAND = RandomSource.create();

    private StarlightCraftingEffects() {}

    /** Sparks that fly up from the item. */
    public static void playRising(@Nonnull Vec3 from, @Nonnull Color color, float minScale, int minAge) {
        for (int i = 0; i < 3; i++) {
            double tilt = Math.toRadians(10 + RAND.nextInt(20));
            double angle = RAND.nextFloat() * Math.PI * 2;
            Vec3 motion = new Vec3(Math.sin(tilt) * Math.cos(angle), Math.cos(tilt), Math.sin(tilt) * Math.sin(angle))
                    .scale(0.07 + RAND.nextFloat() * 0.04);
            Vec3 at = from.add((RAND.nextFloat() - 0.5) * 0.3, (RAND.nextFloat() - 0.5) * 0.3,
                    (RAND.nextFloat() - 0.5) * 0.3);
            EffectHelper.sparkle(at, color, minScale + RAND.nextFloat() * 0.2F, minAge + RAND.nextInt(20))
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }

    /** Sparks that the item draws in. */
    public static void playDrawnIn(@Nonnull Vec3 target, @Nonnull Color color, float scale, float scaleSpread) {
        for (int i = 0; i < 4; i++) {
            Vec3 direction = new Vec3(RAND.nextFloat() - 0.5, RAND.nextFloat() - 0.5, RAND.nextFloat() - 0.5).normalize();
            EffectHelper.sparkleTo(target.add(direction.scale(3 + RAND.nextFloat())), target, Vec3.ZERO, 0.1, color,
                            scale + RAND.nextFloat() * scaleSpread, 20 + RAND.nextInt(20))
                    .setAlphaController(fx -> fx.setAlpha(getPyramidAlpha(fx)
                            * CrystalEffects.getNearAlpha(fx, target)));
        }
    }

    public static void playInBlock(@Nonnull BlockPos pos, @Nonnull Color color) {
        for (int i = 0; i < 4; i++) {
            EffectHelper.sparkle(Vec3.atLowerCornerOf(pos).add(RAND.nextFloat(), RAND.nextFloat(), RAND.nextFloat()),
                            color, 0.1F + RAND.nextFloat() * 0.1F, 30 + RAND.nextInt(20))
                    .setAlphaController(fx -> fx.setAlpha(getPyramidAlpha(fx)));
        }
    }

    private static float getPyramidAlpha(@Nonnull EntityVisualFX fx) {
        return 1F - Math.abs(1F - fx.getAgeProgress() * 2F);
    }
}
