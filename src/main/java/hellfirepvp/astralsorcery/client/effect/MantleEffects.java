/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectAevitas;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectArmara;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectBootes;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectDiscidia;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectFornax;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectHorologium;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectLucerna;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectMineralis;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectOctans;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectPelotrio;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectVicio;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/** What can be seen around someone that wears a mantle. */
@OnlyIn(Dist.CLIENT)
public final class MantleEffects {

    private static final RandomSource RAND = RandomSource.create();
    private static final int MAX_HIGHLIGHTED_BLOCKS = 10;

    private MantleEffects() {}

    public static void play(@Nonnull Player player, @Nonnull MantleEffect effect) {
        Vec3 offset = Vec3.ZERO;
        float chance = 0.15F;
        if (effect instanceof MantleEffectAevitas) {
            chance = 0.1F;
            if (MantleEffectAevitas.isStandingOnAir(player)) {
                playWalkableAir(player);
            }
        } else if (effect instanceof MantleEffectArmara armara) {
            playImmunityStacks(player, armara.getImmunityStacks(player));
        } else if (effect instanceof MantleEffectDiscidia discidia) {
            chance = discidia.getLastAttackDamage(player) > 0 ? 0.2F : 0.1F;
        } else if (effect instanceof MantleEffectFornax) {
            chance = player.isOnFire() ? 0.75F : 0.25F;
        } else if (effect instanceof MantleEffectHorologium) {
            ItemStack mantle = player.getItemBySlot(EquipmentSlot.CHEST);
            chance = player.getCooldowns().isOnCooldown(mantle.getItem()) ? 0.2F : 0.4F;
        } else if (effect instanceof MantleEffectLucerna) {
            playLucerna(player, effect);
        } else if (effect instanceof MantleEffectMineralis) {
            if (RAND.nextBoolean()) {
                playHeldBlockHighlight(player);
            }
        } else if (effect instanceof MantleEffectOctans) {
            chance = player.isEyeInFluid(FluidTags.WATER) ? 0.3F : 0.1F;
        } else if (effect instanceof MantleEffectVicio) {
            if (isGliding(player)) {
                chance = getCamera().isMirrored() ? 0.7F : 0.1F;
                offset = player.getDeltaMovement().scale(-1.5);
            }
        } else if (!(effect instanceof MantleEffectBootes || effect instanceof MantleEffectPelotrio)) {
            chance = 0.1F;
        }
        playCapeSparkles(player, effect, chance, offset);
    }

    private static boolean isGliding(@Nonnull Player player) {
        return player.isFallFlying() || !player.isCreative() && !player.isSpectator() && player.getAbilities().flying;
    }

    @Nonnull
    private static CameraType getCamera() {
        return Minecraft.getInstance().options.getCameraType();
    }

    private static void playCapeSparkles(@Nonnull Player player, @Nonnull MantleEffect effect, float chance,
                                         @Nonnull Vec3 offset) {
        boolean ownView = player == Minecraft.getInstance().player && getCamera().isFirstPerson();
        if (RAND.nextFloat() >= (ownView ? chance * 0.1F : chance)) return;
        double width = player.getBbWidth() * 0.8;
        Vec3 pos = player.position().add(offset).add(spread(width), RAND.nextFloat() * player.getBbHeight() / 3,
                spread(width));
        Color color = RAND.nextInt(3) == 0 ? effect.getAssociatedConstellation().getTierRenderColor()
                : effect.getAssociatedConstellation().getConstellationColor();
        EffectHelper.sparkle(pos, color, 0.4F + RAND.nextFloat() * 0.4F, 20 + RAND.nextInt(10));
        if (RAND.nextFloat() > 0.35F) {
            EffectHelper.sparkle(pos, Color.WHITE, 0.2F + RAND.nextFloat() * 0.2F, 10 + RAND.nextInt(10));
        }
    }

    private static double spread(double size) {
        return RAND.nextFloat() * size * (RAND.nextBoolean() ? 1 : -1);
    }

    private static void playWalkableAir(@Nonnull Player player) {
        for (int i = 0; i < 5; i++) {
            float angle = RAND.nextFloat() * Mth.TWO_PI;
            float distance = RAND.nextFloat() * 5;
            Vec3 pos = player.position().add(Mth.cos(angle) * distance, 0.15 - RAND.nextFloat() * 0.4,
                    Mth.sin(angle) * distance);
            Vec3 motion = Vector3.random().normalize().multiply(0.004).toVec3();
            EffectHelper.sparkle(pos, RAND.nextInt(3) == 0 ? Color.WHITE : ColorsAS.RITUAL_CONSTELLATION_AEVITAS,
                    0.25F + RAND.nextFloat() * 0.15F, 45 + RAND.nextInt(20)).setMotion(motion.x, motion.y, motion.z);
        }
    }

    private static void playImmunityStacks(@Nonnull Player player, int stacks) {
        Vec3 center = player.position().add(0, player.getBbHeight() / 3 * 2, 0);
        // The same orbits every time
        Random random = new Random(player.getUUID().hashCode());
        for (int i = 0; i < stacks; i++) {
            playImmunityStack(player, center, random);
        }
    }

    private static void playImmunityStack(@Nonnull Player player, @Nonnull Vec3 center, @Nonnull Random random) {
        Vector3 axis = Vector3.random(random);
        axis.setX(axis.getX() * 0.35).setZ(axis.getZ() * 0.35);
        int circleTicks = 80 + random.nextInt(50);
        double angle = Math.PI * 2 * (player.tickCount % circleTicks) / circleTicks;
        Vec3 direction = axis.clone().perpendicular().normalize().rotate(angle, axis).normalize().toVec3();
        Vec3 pos = center.add(direction.scale(random.nextFloat() * 0.4 + 0.9));
        float alpha = 0.8F;
        if (getCamera().isFirstPerson()) {
            // Don't block the view
            double degrees = Math.toDegrees(Math.acos(Mth.clamp(player.getLookAngle().dot(direction), -1, 1)));
            if (degrees < 70) {
                alpha *= (float) Mth.clamp((degrees - 40) / 40, 0, 1);
            }
        }
        float scale = RAND.nextFloat() * 0.2F + 0.2F;
        fading(pos, ColorsAS.MANTLE_ARMARA_STACKS, scale, 20 + RAND.nextInt(20), alpha);
        fading(pos, Color.WHITE, scale * 0.4F, 10 + RAND.nextInt(10), alpha);
    }

    private static void fading(@Nonnull Vec3 pos, @Nonnull Color color, float scale, int maxAge, float alpha) {
        EffectHelper.sparkle(pos, color, scale, maxAge)
                .setAlphaController(fx -> fx.setAlpha(alpha * (1F - fx.getAgeProgress())));
    }

    private static void playLucerna(@Nonnull Player player, @Nonnull MantleEffect effect) {
        if (RAND.nextBoolean()) {
            playEntityHighlight(player, effect.getAssociatedConstellation().getConstellationColor());
        }
        if (MantleEffectLucerna.CONFIG.findSpawners.get() && RAND.nextInt(10) == 0) {
            playBlockHighlight(player, ColorsAS.MANTLE_LUCERNA_SPAWNER, tile -> tile instanceof SpawnerBlockEntity);
        }
        if (MantleEffectLucerna.CONFIG.findChests.get() && RAND.nextInt(10) == 0) {
            playBlockHighlight(player, ColorsAS.MANTLE_LUCERNA_INVENTORY,
                    tile -> tile.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent());
        }
    }

    private static void playEntityHighlight(@Nonnull Player player, @Nonnull Color color) {
        AABB box = new AABB(player.blockPosition()).inflate(MantleEffectLucerna.CONFIG.range.get());
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box,
                other -> other.isAlive() && other != player)) {
            if (RAND.nextInt(8) == 0 && entity.distanceTo(player) >= 2) {
                playHighlight(new Vec3(entity.getRandomX(0.5), entity.getRandomY(), entity.getRandomZ(0.5)), color);
            }
        }
    }

    private static void playBlockHighlight(@Nonnull Player player, @Nonnull Color color,
                                           @Nonnull Predicate<BlockEntity> filter) {
        float chance = 0.9F;
        for (BlockPos pos : BlockDiscoverer.searchForTileEntitiesAround(player.level(), player.blockPosition(),
                MantleEffectLucerna.CONFIG.range.get(), filter)) {
            Vec3 at = Vec3.atLowerCornerOf(pos).add(RAND.nextFloat(), RAND.nextFloat(), RAND.nextFloat());
            if (RAND.nextFloat() <= chance && at.distanceTo(player.position()) >= 4) {
                playHighlight(at, color);
                chance *= 0.9F;
            }
        }
    }

    /** Visible through walls. */
    private static void playHighlight(@Nonnull Vec3 pos, @Nonnull Color color) {
        EffectHelper.sparkleThroughWalls(pos, color, 0.4F + RAND.nextFloat() * 0.4F, 30 + RAND.nextInt(15));
        if (RAND.nextFloat() > 0.35F) {
            EffectHelper.sparkleThroughWalls(pos, Color.WHITE, 0.2F + RAND.nextFloat() * 0.2F, 20 + RAND.nextInt(10));
        }
    }

    private static void playHeldBlockHighlight(@Nonnull Player player) {
        ItemStack held = player.getOffhandItem().isEmpty() ? player.getMainHandItem() : player.getOffhandItem();
        BlockState searched = held.isEmpty() ? null : ItemUtils.createBlockState(held);
        if (searched == null || searched.isAir()) return;
        List<BlockPos> found = BlockDiscoverer.searchForBlocksAround(player.level(), player.blockPosition(),
                MantleEffectMineralis.CONFIG.highlightRange.get(), (level, pos, state) -> state == searched);
        int index = RAND.nextInt(Math.max(MAX_HIGHLIGHTED_BLOCKS, found.size()));
        if (index < found.size()) {
            EffectHelper.tumblingBlock(Vec3.atCenterOf(found.get(index)), searched, 40 + RAND.nextInt(10));
        }
    }
}
