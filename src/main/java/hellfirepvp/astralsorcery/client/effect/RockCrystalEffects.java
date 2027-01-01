package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** How the resonating wand shows rock crystal ores in the ground. */
@OnlyIn(Dist.CLIENT)
public final class RockCrystalEffects {

    private static final float MAX_ALPHA = 150F / 255F;
    private static final double FULL_DISTANCE = 25;

    private RockCrystalEffects() {}

    /** Sparkles on the surface above the ore, brighter the darker it is. */
    public static void playColumn(@Nonnull ClientLevel level, @Nonnull BlockPos ore) {
        RandomSource random = level.getRandom();
        Vec3 at = Vec3.atLowerCornerOf(level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, ore))
                .add(randomOffset(random, 2));
        double x = (random.nextFloat() - 0.5) * 0.02;
        double y = random.nextFloat() * 0.5;
        double z = (random.nextFloat() - 0.5) * 0.02;
        float alpha = MAX_ALPHA * DayTimeHelper.getCurrentDaytimeDistribution(level);
        int amount = 8 + random.nextInt(10);
        for (int i = 0; i < amount; i++) {
            fadingOut(EffectHelper.sparkle(at, ColorsAS.ROCK_CRYSTAL, 0.3F + 0.3F * random.nextFloat(),
                    25 + random.nextInt(30)), alpha)
                    .setMotion(x * (0.2 + 0.8 * random.nextFloat()), y * random.nextFloat(),
                            z * (0.2 + 0.8 * random.nextFloat()));
        }
    }

    /** Sparkles at the ore that are visible through the ground, if it isn't too far away. */
    public static void playSparks(@Nonnull ClientLevel level, @Nonnull BlockPos ore) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        RandomSource random = level.getRandom();
        Vec3 at = Vec3.atLowerCornerOf(ore);
        double distance = at.distanceTo(Minecraft.getInstance().player.position());
        float visibility = (float) Mth.clamp(1 - (distance - FULL_DISTANCE) / FULL_DISTANCE, 0, 1);
        float alpha = MAX_ALPHA * visibility * (0.4F + 0.6F * DayTimeHelper.getCurrentDaytimeDistribution(level));
        for (int i = 0; i < 3; i++) {
            if (random.nextBoolean()) {
                fadingOut(EffectHelper.sparkleThroughWalls(at.add(0.5, 0.5, 0.5).add(randomOffset(random, 1.5)),
                        ColorsAS.ROCK_CRYSTAL, 0.4F, 30 + random.nextInt(10)), alpha);
            }
        }
    }

    @Nonnull
    private static EntityVisualFX fadingOut(@Nonnull EntityVisualFX particle, float alpha) {
        return particle.setAlpha(alpha).setAlphaController(fx -> fx.setAlpha(alpha * (1F - fx.getAgeProgress())));
    }

    @Nonnull
    private static Vec3 randomOffset(@Nonnull RandomSource random, double range) {
        return new Vec3((random.nextDouble() - 0.5) * 2 * range, (random.nextDouble() - 0.5) * 2 * range,
                (random.nextDouble() - 0.5) * 2 * range);
    }
}
