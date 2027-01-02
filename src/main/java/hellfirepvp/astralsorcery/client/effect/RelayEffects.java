package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Starlight that spectral relays collect and send to their altar. */
@OnlyIn(Dist.CLIENT)
public final class RelayEffects {

    private static final int MIN_TRAVEL_TICKS = 30;

    private RelayEffects() {}

    /** Shows that the structure of the relay is complete. */
    public static void playStructure(@Nonnull BlockPos pos, @Nonnull RandomSource random) {
        if (random.nextBoolean()) return;
        EffectHelper.sparkle(Vec3.atBottomCenterOf(pos).add(spread(random), 0, spread(random)),
                        color(random), 0.15F + random.nextFloat() * 0.1F, 30 + random.nextInt(20))
                .setGravity(-0.001F);
    }

    public static void playToAltar(@Nonnull BlockPos pos, @Nonnull BlockPos altar, @Nonnull RandomSource random) {
        Vec3 from = Vec3.atBottomCenterOf(pos).add(0, 0.35, 0);
        Vec3 to = Vec3.atCenterOf(altar);
        int maxAge = (int) (MIN_TRAVEL_TICKS * Math.max(from.distanceTo(to) / 3, 1));
        Vec3 motion = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
                .scale(0.1 + random.nextFloat() * 0.05);
        EffectHelper.sparkleTo(from, to, motion, 0.08, color(random), 0.15F + random.nextFloat() * 0.05F, maxAge);
    }

    @Nonnull
    private static Color color(@Nonnull RandomSource random) {
        return random.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE;
    }

    private static double spread(@Nonnull RandomSource random) {
        return (random.nextDouble() - 0.5) * 2.5;
    }
}
