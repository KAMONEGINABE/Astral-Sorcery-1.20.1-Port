package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.resource.AbstractRenderableTexture;
import hellfirepvp.astralsorcery.common.crafting.nojson.FountainEffectRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect.OperationSegment;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffectVortex;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityFountain;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/** What can be seen of a working evershifting fountain. */
@OnlyIn(Dist.CLIENT)
public final class FountainEffects {

    private static final Random RAND = new Random();
    private static final Map<BlockEntityFountain, FountainEffects> FOUNTAINS = new WeakHashMap<>();

    private OperationSegment lastSegment = OperationSegment.INACTIVE;
    @Nullable
    private EntityVisualFX plane = null;
    @Nullable
    private EntityVisualFX vortex = null;
    private final List<Ring> rings = List.of(new Ring(1.2F), new Ring(2F), new Ring(2.8F));

    private FountainEffects() {}

    public static void tick(@Nonnull BlockEntityFountain fountain) {
        FountainEffects effects = FOUNTAINS.computeIfAbsent(fountain, key -> new FountainEffects());
        FountainEffect<?> effect = fountain.getCurrentEffect();
        OperationSegment segment = fountain.hasMultiblock() ? fountain.getSegment() : OperationSegment.INACTIVE;
        if (effect != null && segment != OperationSegment.INACTIVE) {
            effects.play(fountain, effect, segment);
        }
        effects.lastSegment = segment;
    }

    private void play(@Nonnull BlockEntityFountain fountain, @Nonnull FountainEffect<?> effect,
                      @Nonnull OperationSegment segment) {
        boolean isVortex = effect == FountainEffectRegistry.EFFECT_VORTEX;
        BlockPos pos = fountain.getBlockPos();
        float percent = segment.getPercent(fountain.getOperationTick());
        if (plane == null || plane.isDead()) {
            AbstractRenderableTexture texture =
                    isVortex ? TexturesAS.TEX_FOUNTAIN_VORTEX : TexturesAS.TEX_FOUNTAIN_LIQUID;
            plane = new FXSpritePlane(Vec3.atCenterOf(pos), texture.getKey(), isVortex ? 5 : 4, 8,
                    () -> isShown(fountain, effect, OperationSegment.STARTUP)).setRotation(45F).setScale(5.5F);
            EffectManager.getInstance().spawn(plane);
        }
        plane.setAlpha(OperationSegment.STARTUP.getPercent(fountain.getOperationTick()));

        float ring = switch (segment) {
            case STARTUP -> percent;
            case PREPARATION -> 1F - percent;
            default -> 0.2F;
        };
        playInflow(pos, ring);
        playArcs(pos, segment == OperationSegment.RUNNING ? 0.6F : ring);
        if (isVortex) {
            playVortex(fountain, effect, segment, percent);
        } else {
            playDigging(fountain, segment, percent);
        }
    }

    private static boolean isShown(@Nonnull BlockEntityFountain fountain, @Nonnull FountainEffect<?> effect,
                                   @Nonnull OperationSegment from) {
        return !fountain.isRemoved() && fountain.getLevel() == Minecraft.getInstance().level
                && fountain.hasMultiblock() && fountain.getCurrentEffect() == effect
                && fountain.getSegment().compareTo(from) >= 0;
    }

    private static void playInflow(@Nonnull BlockPos pos, float chance) {
        for (int i = 0; i < 18; i++) {
            if (RAND.nextFloat() < chance) {
                Vec3 at = Vec3.atLowerCornerOf(pos)
                        .add(RAND.nextFloat() * 7 - 3, RAND.nextFloat(), RAND.nextFloat() * 7 - 3);
                drawnTo(at, Vec3.atCenterOf(pos), Color.WHITE);
            }
        }
    }

    private static void playArcs(@Nonnull BlockPos pos, float chance) {
        if (RAND.nextFloat() < chance && RAND.nextInt(8) == 0) {
            EffectHelper.lightning(onCircle(pos), onCircle(pos), ColorsAS.EFFECT_BLUE_LIGHT, 8, 0.3F, 12);
        }
    }

    @Nonnull
    private static Vec3 onCircle(@Nonnull BlockPos pos) {
        float angle = RAND.nextFloat() * Mth.TWO_PI;
        return Vec3.atCenterOf(pos).add(Mth.cos(angle) * 4, 0, Mth.sin(angle) * 4);
    }

    // -------------------------------------------------------------------------
    // Neromantic prime
    // -------------------------------------------------------------------------

    private void playDigging(@Nonnull BlockEntityFountain fountain, @Nonnull OperationSegment segment, float percent) {
        BlockPos pos = fountain.getBlockPos();
        Vec3 corner = Vec3.atLowerCornerOf(pos);
        int bottom = fountain.getLevel() == null ? 0 : fountain.getLevel().getMinBuildHeight();
        if (segment == OperationSegment.PREPARATION) {
            for (int i = 0; i < 12; i++) {
                if (RAND.nextFloat() < percent) {
                    drawnTo(corner.add(RAND.nextFloat() * 1.8 - 0.4, RAND.nextFloat() * -3, RAND.nextFloat() * 1.8 - 0.4),
                            Vec3.atCenterOf(pos), RAND.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE);
                }
            }
        }
        if (segment != OperationSegment.RUNNING) return;
        for (int i = 0; i < 2; i++) {
            EffectHelper.sparkle(corner.add(0.3 + RAND.nextFloat() * 0.4, RAND.nextFloat() * -1.7,
                            0.3 + RAND.nextFloat() * 0.4), randomColor(), 0.25F, 40)
                    .setMotion(0, RAND.nextFloat() * -0.008, 0);
        }
        if (fountain.getTicksExisted() % 40 == 0) {
            Vec3 from = corner.add(0.5, 1.5, 0.5).add(Vector3.random().multiply(0.1).toVec3());
            EffectHelper.lightbeam(from, new Vec3(from.x, bottom, from.z), Color.WHITE, 6F + RAND.nextFloat() * 2F, 64);
        }
        if (lastSegment == OperationSegment.PREPARATION) {
            for (int y = bottom; y <= pos.getY(); y++) {
                for (int i = 0; i < 4; i++) {
                    EffectHelper.sparkle(new Vec3(pos.getX() + RAND.nextFloat(), y + RAND.nextFloat(),
                            pos.getZ() + RAND.nextFloat()), ColorsAS.DEFAULT_GENERIC_PARTICLE,
                            0.2F + RAND.nextFloat() * 0.1F, 20 + RAND.nextInt(40));
                }
            }
            Vec3 center = Vec3.atCenterOf(pos);
            EffectHelper.lightbeam(center, new Vec3(center.x, bottom, center.z), ColorsAS.EFFECT_BLUE_LIGHT, 1.5F, 64);
        }
    }

    // -------------------------------------------------------------------------
    // Ichosic prime
    // -------------------------------------------------------------------------

    private void playVortex(@Nonnull BlockEntityFountain fountain, @Nonnull FountainEffect<?> effect,
                            @Nonnull OperationSegment segment, float percent) {
        Vec3 center = Vec3.atCenterOf(fountain.getBlockPos());
        Vec3 core = center.subtract(0, FountainEffectVortex.DEPTH, 0);
        switch (segment) {
            case STARTUP -> playCore(center, percent);
            case PREPARATION -> {
                playCore(center, 1F - percent * 2F);
                // Something sinks from the fountain to where the vortex will be
                Vec3 at = center.subtract(0, 0.5 + 3.5 * Math.min(1F, percent * 2F), 0);
                burst(at, 15, 0.035 * (percent <= 0.5F ? 1F : 1F - percent));
            }
            default -> {
                if (lastSegment == OperationSegment.PREPARATION) {
                    burst(core, 140, 0.15);
                }
                if (vortex == null || vortex.isDead()) {
                    vortex = EffectHelper.facingSprite(core, TexturesAS.TEX_ATTUNEMENT_FLARE, 8, 6, 2F,
                            fx -> isShown(fountain, effect, OperationSegment.RUNNING));
                }
                for (Ring ring : rings) {
                    ring.tick();
                    for (int i = 0; i < 3; i++) {
                        ring.spawnParticle(core);
                    }
                }
                for (int i = 0; i < 2; i++) {
                    Vec3 motion = direction().scale(0.01);
                    EffectHelper.sparkle(center.subtract(0, 1.15, 0), randomColor(), 0.25F, 40)
                            .setMotion(motion.x, motion.y, motion.z);
                }
                for (int i = 0; i < 3; i++) {
                    Vec3 offset = Vector3.random().multiply(4.5).toVec3();
                    Vec3 motion = offset.normalize().scale(-1.0 / (20 + RAND.nextInt(10)));
                    EffectHelper.sparkle(core.add(offset), Color.WHITE, 0.2F + RAND.nextFloat() * 0.1F, 40)
                            .setMotion(motion.x, motion.y, motion.z);
                }
            }
        }
    }

    private static void playCore(@Nonnull Vec3 center, float chance) {
        Vec3 target = center.subtract(0, 1, 0);
        for (int i = 0; i < 18; i++) {
            if (RAND.nextFloat() < chance) {
                drawnTo(target.add(RAND.nextFloat() * 3 - 1.5, RAND.nextFloat() * 2 - 1, RAND.nextFloat() * 3 - 1.5),
                        target, Color.WHITE);
            }
        }
    }

    private static void burst(@Nonnull Vec3 center, int amount, double speed) {
        for (int i = 0; i < amount; i++) {
            Vec3 offset = Vector3.random().multiply(0.1).toVec3();
            Vec3 motion = Vector3.random().multiply(speed).toVec3();
            EffectHelper.sparkle(center.add(offset), Color.WHITE, 0.2F + RAND.nextFloat() * 0.1F, 20 + RAND.nextInt(40))
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }

    // -------------------------------------------------------------------------

    private static void drawnTo(@Nonnull Vec3 from, @Nonnull Vec3 target, @Nonnull Color color) {
        Vec3 motion = target.subtract(from).normalize().scale(1 / 30.0);
        EffectHelper.sparkle(from, color, 0.2F + RAND.nextFloat() * 0.1F, 20 + RAND.nextInt(40))
                .setMotion(motion.x, motion.y, motion.z);
    }

    @Nonnull
    private static Vec3 direction() {
        return Vector3.random().normalize().toVec3();
    }

    @Nonnull
    private static Color randomColor() {
        return new Color(Color.HSBtoRGB(RAND.nextFloat(), 1F, 1F));
    }

    /** A ring of particles that tilts from one random direction to the next. */
    private static final class Ring {

        private final float size;
        private Vec3 lastAxis = randomAxis();
        private Vec3 nextAxis = randomAxis();
        private int age = 0;
        private int duration = 1;

        private Ring(float size) {
            this.size = size;
        }

        @Nonnull
        private static Vec3 randomAxis() {
            Vec3 axis = direction();
            return new Vec3(axis.x, Math.abs(axis.y), axis.z);
        }

        private void tick() {
            if (++age >= duration) {
                lastAxis = nextAxis;
                nextAxis = randomAxis();
                age = 0;
                duration = 1 + RAND.nextInt(55);
            }
        }

        private void spawnParticle(@Nonnull Vec3 center) {
            double angle = RAND.nextDouble() * Math.PI * 2;
            double distance = size * (0.9 + RAND.nextFloat() * 0.2);
            Vec3 drift = direction().scale(0.005);
            Vec3 start = center.add(getOffset(angle, distance));
            EffectHelper.sparkle(start, Color.WHITE, 0.2F + RAND.nextFloat() * 0.1F, 30 + RAND.nextInt(15))
                    .setMotionController(fx -> {
                        Vec3 at = center.add(getOffset(angle, distance)).add(drift.scale(fx.getAge()));
                        fx.setMotion(at.x - fx.getPosX(), at.y - fx.getPosY(), at.z - fx.getPosZ());
                    });
        }

        @Nonnull
        private Vec3 getOffset(double angle, double distance) {
            double progress = Mth.clamp(Math.atan(20.0 * age / duration - 10) / 2.9423 + 0.5, 0, 1);
            Vector3 axis = new Vector3(lastAxis.lerp(nextAxis, progress));
            return axis.clone().perpendicular().normalize().multiply(distance).rotate(angle, axis).toVec3();
        }
    }
}
