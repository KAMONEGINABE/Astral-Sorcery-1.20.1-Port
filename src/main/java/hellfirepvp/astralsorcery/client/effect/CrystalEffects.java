package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.resource.AbstractRenderableTexture;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster.GrowthStageType;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.Map;
import java.util.WeakHashMap;

/** Particles around growing crystals and collector crystals. */
@OnlyIn(Dist.CLIENT)
public final class CrystalEffects {

    private static final RandomSource RAND = RandomSource.create();
    private static final int ORBITS = 4;
    private static final int BURST_COLUMNS = 8;
    private static final int BURST_ROWS = 5;
    private static final Map<BlockEntityCollectorCrystal, FXSource[]> ORBITALS = new WeakHashMap<>();

    private CrystalEffects() {}

    // =========================================================================
    // Clusters
    // =========================================================================

    /** Starmetal below celestial crystals makes them grow faster. */
    public static void playStarmetal(@Nonnull BlockPos pos) {
        Vec3 corner = Vec3.atLowerCornerOf(pos);
        if (RAND.nextInt(9) == 0) {
            EffectHelper.sparkle(corner.add(0.1 + RAND.nextFloat() * 0.8, 0, 0.1 + RAND.nextFloat() * 0.8),
                            ColorsAS.DEFAULT_GENERIC_PARTICLE, 0.1F + RAND.nextFloat() * 0.15F, 40)
                    .setMotion(0, 0.02 + RAND.nextFloat() * 0.05, 0);
        }
        if (RAND.nextInt(4) == 0) {
            EffectHelper.sparkle(corner.add(RAND.nextFloat(), 0.05, RAND.nextFloat()),
                    ColorsAS.DEFAULT_GENERIC_PARTICLE, 0.06F + RAND.nextFloat() * 0.05F, 40);
        }
    }

    public static void playGrownCelestial(@Nonnull BlockPos pos) {
        if (RAND.nextInt(4) == 0) {
            EffectHelper.sparkle(Vec3.atLowerCornerOf(pos).add(RAND.nextFloat(), RAND.nextFloat(), RAND.nextFloat()),
                    Color.WHITE, 0.1F + RAND.nextFloat() * 0.15F, 40);
        }
    }

    public static void playGrownGem(@Nonnull BlockState state, @Nonnull BlockPos pos, @Nonnull Color color) {
        EffectHelper.sparkle(Vec3.atCenterOf(pos).add(getOffset(state, pos)).add(spread(0.5)), color,
                0.1F + RAND.nextFloat() * 0.05F, 15 + RAND.nextInt(5));
    }

    public static void playCelestialBreak(@Nonnull BlockPos pos) {
        playBurst(Vec3.atLowerCornerOf(pos).add(0.5, 0.4, 0.5)
                .add(getOffset(BlocksAS.CELESTIAL_CRYSTAL_CLUSTER.get().defaultBlockState(), pos)));
    }

    public static void playGemBreak(@Nonnull BlockPos pos, @Nonnull GrowthStageType stage) {
        AbstractRenderableTexture texture = switch (stage) {
            case STAGE_2_SKY -> TexturesAS.TEX_GEM_CRYSTAL_BURST_SKY;
            case STAGE_2_DAY -> TexturesAS.TEX_GEM_CRYSTAL_BURST_DAY;
            case STAGE_2_NIGHT -> TexturesAS.TEX_GEM_CRYSTAL_BURST_NIGHT;
            default -> TexturesAS.TEX_GEM_CRYSTAL_BURST;
        };
        burst(Vec3.atLowerCornerOf(pos).add(0.5, 0.3, 0.5)
                        .add(getOffset(BlocksAS.GEM_CRYSTAL_CLUSTER.get().defaultBlockState(), pos)), texture,
                stage.getGrowthStage() == 2 ? 1.2F : 0.5F);
    }

    /** Shards of a crystal that fly apart. */
    public static void playBurst(@Nonnull Vec3 pos) {
        burst(pos, switch (RAND.nextInt(3)) {
            case 2 -> TexturesAS.TEX_CRYSTAL_EFFECT_3;
            case 1 -> TexturesAS.TEX_CRYSTAL_EFFECT_2;
            default -> TexturesAS.TEX_CRYSTAL_EFFECT_1;
        }, 1.5F);
    }

    private static void burst(@Nonnull Vec3 pos, @Nonnull AbstractRenderableTexture texture, float scale) {
        EffectHelper.facingSprite(pos, texture, BURST_COLUMNS, BURST_ROWS, scale, sprite -> true)
                .setMaxAge(BURST_COLUMNS * BURST_ROWS);
    }

    @Nonnull
    private static Vec3 getOffset(@Nonnull BlockState state, @Nonnull BlockPos pos) {
        return Minecraft.getInstance().level == null ? Vec3.ZERO
                : state.getOffset(Minecraft.getInstance().level, pos);
    }

    // =========================================================================
    // Collector crystals
    // =========================================================================

    public static void playCollector(@Nonnull BlockEntityCollectorCrystal crystal) {
        Vec3 center = Vec3.atCenterOf(crystal.getBlockPos());
        IWeakConstellation constellation = crystal.getAttunedConstellation();
        if (!crystal.isEnhanced() || !crystal.doesSeeSky() || constellation == null) {
            if (RAND.nextBoolean()) {
                playAround(center, crystal.isCelestial() ? ColorsAS.CELESTIAL_CRYSTAL : ColorsAS.ROCK_CRYSTAL);
            }
            return;
        }
        Color color = constellation.getConstellationColor();
        playAround(center, color);
        FXSource[] orbitals = ORBITALS.computeIfAbsent(crystal, key -> new FXSource[ORBITS]);
        for (int i = 0; i < ORBITS; i++) {
            if (orbitals[i] == null || orbitals[i].isDead()) {
                orbitals[i] = orbit(center, color);
            }
        }

        BlockPos pool = crystal.getBlockPos().offset(BlockEntityCollectorCrystal.OFFSETS_LIQUID_STARLIGHT[
                RAND.nextInt(BlockEntityCollectorCrystal.OFFSETS_LIQUID_STARLIGHT.length)]);
        Vec3 from = Vec3.atLowerCornerOf(pool).add(RAND.nextFloat(), 0.85, RAND.nextFloat());
        Vec3 motion = center.subtract(from).normalize().scale(0.08);
        Color drawn = switch (RAND.nextInt(3)) {
            case 0 -> Color.WHITE;
            case 1 -> color;
            default -> color.brighter();
        };
        EffectHelper.sparkle(from, drawn, 0.2F + RAND.nextFloat() * 0.1F, 30 + RAND.nextInt(10))
                .setMotion(motion.x, motion.y, motion.z)
                .setAlphaController(fx -> fx.setAlpha((1F - fx.getAgeProgress()) * getNearAlpha(fx, center)));
        if (RAND.nextInt(80) == 0) {
            EffectHelper.lightning(center, from, color, 8, 0.2F, 12);
        }
    }

    /** Fades things out that are less than two blocks away from the target. */
    static float getNearAlpha(@Nonnull EntityVisualFX fx, @Nonnull Vec3 target) {
        return (float) Math.min(1, target.distanceTo(new Vec3(fx.getPosX(), fx.getPosY(), fx.getPosZ())) / 2);
    }

    private static void playAround(@Nonnull Vec3 center, @Nonnull Color color) {
        EffectHelper.sparkle(center.add(spread(0.75)), color, 0.2F + RAND.nextFloat() * 0.1F, 20 + RAND.nextInt(10));
    }

    /** Something that flies around the crystal once and leaves a trail. */
    @Nonnull
    private static FXSource orbit(@Nonnull Vec3 center, @Nonnull Color color) {
        Vector3 axis = Vector3.random().normalize();
        Vector3 start = axis.clone().perpendicular().normalize().multiply(0.8 + RAND.nextFloat() * 0.5);
        int ticks = 40 + RAND.nextInt(30);
        return EffectManager.getInstance().spawn(new FXSource(center, ticks, age -> {
            Vec3 at = center.add(start.clone().rotate(Math.PI * 2 * age / ticks, axis).toVec3());
            if (RAND.nextInt(2) == 0) {
                EffectHelper.sparkle(at, color, 0.15F, 15);
            }
            if (RAND.nextInt(5) == 0) {
                Vec3 motion = Vector3.random().normalize().multiply(0.02 + RAND.nextFloat() * 0.01).toVec3();
                EffectHelper.sparkle(at, color.brighter(), 0.1F + RAND.nextFloat() * 0.1F, 25)
                        .setMotion(motion.x, motion.y, motion.z);
            }
        }));
    }

    @Nonnull
    private static Vec3 spread(double range) {
        return new Vec3((RAND.nextFloat() * 2 - 1) * range, (RAND.nextFloat() * 2 - 1) * range,
                (RAND.nextFloat() * 2 - 1) * range);
    }
}
