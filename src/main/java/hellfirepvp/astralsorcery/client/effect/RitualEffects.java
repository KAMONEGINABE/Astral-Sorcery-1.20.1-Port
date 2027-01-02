package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectAevitas;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectArmara;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectBootes;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectDiscidia;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectEvorsio;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectFornax;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectHorologium;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectLucerna;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectMineralis;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectOctans;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectPelotrio;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectVicio;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffect;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectRegistry;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Visual effects of ritual pedestals, ritual anchors, and of the rituals of each constellation. */
public final class RitualEffects {

    private static final RandomSource RAND = RandomSource.create();
    private static final Vec3 ANCHOR = Vec3.atCenterOf(BlockEntityRitualPedestal.RITUAL_ANCHOR_OFFSET);
    private static final Map<BlockEntityRitualPedestal, FXSpritePlane> HALOS = new WeakHashMap<>();

    private RitualEffects() {}

    // =========================================================================
    // Pedestal
    // =========================================================================

    public static void tickPedestal(@Nonnull BlockEntityRitualPedestal pedestal) {
        Level level = pedestal.getLevel();
        IWeakConstellation constellation = pedestal.getRitualConstellation();
        if (level == null || constellation == null) return;
        Color color = constellation.getConstellationColor();
        Vec3 corner = Vec3.atLowerCornerOf(pedestal.getBlockPos());
        float night = DayTimeHelper.getCurrentDaytimeDistribution(level);
        List<BlockPos> activeMirrors = pedestal.getMirrors().entrySet().stream()
                .filter(Map.Entry::getValue).map(Map.Entry::getKey).toList();

        showHalo(pedestal, corner, night);
        int chance = 15 + (int) ((1F - pedestal.getWorkProgress()) * 50F);
        if (RAND.nextInt(chance) == 0) {
            Vec3 from = corner.add(0.5, 0.05, 0.5).add(spread(0.05));
            EffectHelper.lightbeam(from, from.add(0, 6, 0), Color.WHITE, 1.5F, 64)
                    .setAlphaMultiplier(0.5F + 0.4F * night);
        }
        if (!activeMirrors.isEmpty() && DayTimeHelper.isNight(level) && RAND.nextInt(chance * 2) == 0) {
            Vec3 from = corner.add(0.5, -0.6, 0.5).add(spread(2).multiply(1, 0.5, 1));
            EffectHelper.lightbeam(from, from.add(0, 5 + RAND.nextInt(3), 0), color, 1.3F, 64)
                    .setAlphaMultiplier(0.8F * night);
        }
        Vec3 ground = corner.add(0.5, 0.02, 0.5).add(horizontalDirection().scale(RAND.nextFloat() * 4));
        EffectHelper.sparkle(ground, color, 0.3F + RAND.nextFloat() * 0.15F, 25 + RAND.nextInt(15))
                .setGravity(-0.001F);
        if (RAND.nextInt(3) == 0) {
            for (int i = 0; i < 3; i++) {
                moving(corner.add(0.5, 1.35, 0.5).add(direction().scale(0.6)), direction().scale(0.02), color,
                        0.15F + RAND.nextFloat() * 0.05F, 16 + RAND.nextInt(15));
            }
            if (RAND.nextInt(3) == 0) {
                Vec3 to = activeMirrors.isEmpty() ? corner.add(0.5, 3.5 + RAND.nextFloat() * 2.5, 0.5)
                        : corner.add(Vec3.atCenterOf(activeMirrors.get(RAND.nextInt(activeMirrors.size()))));
                EffectHelper.lightning(corner.add(0.5, 1.2, 0.5), to, color, 6, 0.2F, 12);
            }
        }
        BlockPos link = pedestal.getRitualLinkTo();
        if (link != null && RAND.nextBoolean()) {
            EffectHelper.sparkleTo(corner.add(RAND.nextFloat() * 0.5 + 0.25, 0.1, RAND.nextFloat() * 0.5 + 0.25),
                    corner.add(ANCHOR), direction().add(0, 2, 0).normalize().scale(0.1), 0.1, Color.WHITE,
                    0.2F + RAND.nextFloat() * 0.15F, 30 + RAND.nextInt(50)).setAlphaFadeInOut(0.7F);
        }
        if (pedestal.getTicksExisted() % 32 == 0) {
            connectMirrors(pedestal, corner);
        }

        play(level, pedestal.getBlockPos(), pedestal, constellation);
        if (link != null && level.isLoaded(link)) {
            play(level, link, pedestal, constellation);
        }
    }

    private static void showHalo(@Nonnull BlockEntityRitualPedestal pedestal, @Nonnull Vec3 corner, float night) {
        FXSpritePlane halo = HALOS.get(pedestal);
        if (halo == null || halo.isDead()) {
            halo = new FXSpritePlane(corner.add(0.5, 0.05, 0.5), TexturesAS.TEX_HALO_RITUAL.getKey(), 8, 6,
                    () -> pedestal.providesEffect() && pedestal.hasLevel()
                            && pedestal.getLevel() == Minecraft.getInstance().level);
            halo.setScale(6.5F);
            HALOS.put(pedestal, EffectManager.getInstance().spawn(halo));
        }
        halo.setAlpha(Math.max(0.05F, night * 0.75F));
    }

    /** Beams to the marks around the pedestal, colored ones where a lens enhances the ritual. */
    private static void connectMirrors(@Nonnull BlockEntityRitualPedestal pedestal, @Nonnull Vec3 corner) {
        pedestal.getMirrors().forEach((offset, connected) -> {
            Vec3 to = corner.add(Vec3.atCenterOf(offset));
            EffectHelper.lightbeam(corner.add(0.5, 0.9, 0.5), to, Color.WHITE, 0.8F, 64);
            if (connected && pedestal.getRitualLinkTo() != null) {
                EffectHelper.lightbeam(corner.add(ANCHOR), to, randomColor(), 0.8F, 64);
            }
        });
    }

    // =========================================================================
    // Anchor
    // =========================================================================

    public static void tickAnchor(@Nonnull BlockEntityRitualLink anchor) {
        if (anchor.getLinkedTo() == null) return;
        Vec3 center = Vec3.atCenterOf(anchor.getBlockPos());
        if (anchor.getTicksExisted() % 4 == 0) {
            int amount = 10 + RAND.nextInt(10);
            double radius = 0.4 - RAND.nextFloat() * 0.1;
            for (int i = 0; i < amount; i++) {
                double angle = Math.PI * 2 * i / amount;
                moving(center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius),
                        new Vec3(0, signed(0.01), 0),
                        RAND.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE, 0.15F, 40);
            }
        }
        moving(center, new Vec3(0, signed(0.015), 0), randomColor(), 0.3F, 40);
    }

    // =========================================================================
    // Rituals
    // =========================================================================

    private static void play(@Nonnull Level level, @Nonnull BlockPos pos,
                             @Nonnull BlockEntityRitualPedestal pedestal, @Nonnull IWeakConstellation constellation) {
        ConstellationEffect effect = ConstellationEffectRegistry.createInstance(constellation);
        if (effect == null) return;
        double size = effect.createProperties(pedestal.getMirrorCount()).getSize();
        Vec3 center = Vec3.atCenterOf(pos);
        boolean atPedestal = pos.equals(pedestal.getBlockPos());
        if (effect instanceof CEffectAevitas) {
            if (RAND.nextBoolean()) {
                EffectHelper.sparkle(inBox(center, size), ColorsAS.RITUAL_CONSTELLATION_AEVITAS, 0.45F, 35)
                        .setGravity(-0.0005F);
            }
        } else if (effect instanceof CEffectArmara) {
            if (pedestal.getTicksExisted() % 20 == 0) {
                spiral(center, ColorsAS.RITUAL_CONSTELLATION_ARMARA, ColorsAS.RITUAL_CONSTELLATION_ARMARA_SECONDARY);
            }
        } else if (effect instanceof CEffectBootes) {
            if (RAND.nextInt(3) == 0) {
                Vec3 at = inBox(center, size);
                Vec3 motion = direction().scale(0.015);
                moving(at, motion, ColorsAS.CONSTELLATION_BOOTES, 0.5F, 30 + RAND.nextInt(20));
                moving(at, motion.reverse(), ColorsAS.CONSTELLATION_BOOTES, 0.5F, 30 + RAND.nextInt(20));
            }
        } else if (effect instanceof CEffectDiscidia) {
            Vec3 at = atPedestal ? center.add(signed(0.1), RAND.nextFloat() * 5, signed(0.1)) : center;
            moving(at, direction().multiply(0.05, 0, 0.05), ColorsAS.CONSTELLATION_DISCIDIA, 0.4F, 35);
        } else if (effect instanceof CEffectEvorsio) {
            moving(center.add(0, atPedestal ? 1 : 0, 0), direction().scale(0.1), ColorsAS.CONSTELLATION_EVORSIO,
                    0.3F + RAND.nextFloat() * 0.4F, 50);
        } else if (effect instanceof CEffectFornax) {
            Vec3 motion = direction().scale(0.04);
            moving(center.add(0, -0.3, 0), new Vec3(motion.x, atPedestal ? 0 : -Math.abs(motion.y), motion.z),
                    fornaxColor(), 0.3F + RAND.nextFloat() * 0.4F, 60 + RAND.nextInt(30)).setGravity(-0.0005F);
        } else if (effect instanceof CEffectHorologium) {
            for (int i = 0; i < 2; i++) {
                EffectHelper.sparkle(inSphere(center, size),
                        RAND.nextBoolean() ? Color.WHITE : ColorsAS.CONSTELLATION_HOROLOGIUM,
                        0.3F + RAND.nextFloat() * 0.5F, 40 + RAND.nextInt(20));
            }
            if (RAND.nextInt(16) == 0) {
                EffectHelper.lightning(inSphere(center, size), inSphere(center, size), Color.WHITE, 8, 0.4F, 12);
            }
        } else if (effect instanceof CEffectLucerna) {
            if (pedestal.getTicksExisted() % 20 == 0) {
                spiral(center, ColorsAS.RITUAL_CONSTELLATION_LUCERNA, Color.WHITE);
            }
        } else if (effect instanceof CEffectMineralis) {
            if (RAND.nextFloat() < 0.6F) {
                moving(inSphere(center, size), direction().scale(0.05),
                        RAND.nextBoolean() ? ColorsAS.CONSTELLATION_MINERALIS
                                : ColorsAS.CONSTELLATION_MINERALIS.brighter(),
                        0.5F + RAND.nextFloat() * 0.25F, 50 + RAND.nextInt(40));
            }
        } else if (effect instanceof CEffectOctans) {
            for (int i = 0; i < Math.max(1, size / 6); i++) {
                EffectHelper.sparkle(center.add(0, size * 0.75, 0)
                                .add(direction().multiply(1, 0, 1).scale(RAND.nextFloat() * size)),
                        RAND.nextBoolean() ? ColorsAS.CONSTELLATION_OCTANS : ColorsAS.CONSTELLATION_OCTANS.darker(),
                        0.6F + RAND.nextFloat() * 0.3F, 100 + RAND.nextInt(60))
                        .setGravity(4.0E-4F + RAND.nextFloat() * 8.0E-4F);
            }
        } else if (effect instanceof CEffectPelotrio) {
            if (RAND.nextFloat() < 0.2F) {
                swirl(inSphere(center, size), ColorsAS.CONSTELLATION_PELOTRIO, Color.WHITE);
            }
        } else if (effect instanceof CEffectVicio && RAND.nextInt(3) == 0) {
            Vec3 at = center.add(signed(4), RAND.nextFloat() * 2, signed(4));
            moving(at, direction().multiply(0.03, 0, 0.03), ColorsAS.RITUAL_CONSTELLATION_VICIO, 0.45F, 40);
            moving(at, new Vec3(0, RAND.nextFloat() * 0.03, 0), ColorsAS.RITUAL_CONSTELLATION_VICIO, 0.45F, 40);
        }
    }

    /** Two sparkling points that circle upwards around the center. */
    private static void spiral(@Nonnull Vec3 center, @Nonnull Color primary, @Nonnull Color secondary) {
        orbit(center, new Vec3(0, 1, 0), 0.05, (2 + RAND.nextInt(2)) * 20, primary, secondary, 2, 3);
    }

    private static void swirl(@Nonnull Vec3 center, @Nonnull Color primary, @Nonnull Color secondary) {
        orbit(center, direction(), 0, 40, primary, secondary, 4, 4);
    }

    private static void orbit(@Nonnull Vec3 center, @Nonnull Vec3 axis, double rise, int age, @Nonnull Color primary,
                              @Nonnull Color secondary, int primaryChance, int secondaryChance) {
        double radius = 0.8 + RAND.nextFloat() * 0.7;
        int ticksPerRotation = 20 + RAND.nextInt(20);
        Vec3 side = axis.cross(Math.abs(axis.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 other = axis.cross(side);
        double start = RAND.nextDouble() * Math.PI * 2;
        EffectManager.getInstance().spawn(new FXSource(center, age, tick -> {
            double angle = start + Math.PI * 2 * tick / ticksPerRotation;
            Vec3 offset = side.scale(Math.cos(angle) * radius).add(other.scale(Math.sin(angle) * radius));
            Vec3 middle = center.add(0, rise * tick, 0);
            for (Vec3 at : List.of(middle.add(offset), middle.subtract(offset))) {
                if (RAND.nextInt(primaryChance) == 0) {
                    moving(at, new Vec3(signed(0.01), signed(0.01), signed(0.01)), primary, 0.25F, 45);
                }
                if (RAND.nextInt(secondaryChance) == 0) {
                    moving(at, new Vec3(signed(0.025), signed(0.025), signed(0.025)), secondary, 0.25F, 35);
                }
            }
        }));
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    @Nonnull
    private static EntityVisualFX moving(@Nonnull Vec3 at, @Nonnull Vec3 motion, @Nonnull Color color, float scale,
                                         int maxAge) {
        return EffectHelper.sparkle(at, color, scale, maxAge).setMotion(motion.x, motion.y, motion.z);
    }

    /** Somewhere in the flat box around the center that is half as wide as the ritual. */
    @Nonnull
    private static Vec3 inBox(@Nonnull Vec3 center, double size) {
        return center.add(signed(size / 2), RAND.nextFloat() * size / 4, signed(size / 2));
    }

    @Nonnull
    private static Vec3 inSphere(@Nonnull Vec3 center, double size) {
        return center.add(direction().scale(RAND.nextFloat() * size));
    }

    @Nonnull
    private static Vec3 direction() {
        return new Vec3(RAND.nextGaussian(), RAND.nextGaussian(), RAND.nextGaussian()).normalize();
    }

    @Nonnull
    private static Vec3 horizontalDirection() {
        return direction().multiply(1, 0, 1).normalize();
    }

    @Nonnull
    private static Vec3 spread(double range) {
        return new Vec3(signed(range), signed(range), signed(range));
    }

    private static double signed(double range) {
        return (RAND.nextFloat() - RAND.nextFloat()) * range;
    }

    @Nonnull
    private static Color randomColor() {
        return new Color(Color.HSBtoRGB(RAND.nextFloat(), 1F, 1F));
    }

    @Nonnull
    private static Color fornaxColor() {
        return switch (RAND.nextInt(4)) {
            case 0 -> ColorsAS.CONSTELLATION_FORNAX.brighter();
            case 1, 2 -> ColorsAS.CONSTELLATION_FORNAX.darker();
            default -> ColorsAS.CONSTELLATION_FORNAX.darker().darker();
        };
    }
}
