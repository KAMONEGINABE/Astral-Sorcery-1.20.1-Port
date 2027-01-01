package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;

/**
 * Keeps mobs from spawning, pushes away mobs and projectiles and protects players.
 * Corrupted, it makes mobs stronger.
 */
public class CEffectArmara extends ConstellationEffect {

    private static final float PUSH_STRENGTH = 0.4F;

    public static final ArmaraConfig CONFIG = new ArmaraConfig();

    private final SpawnDenyRegion spawnDeny = new SpawnDenyRegion();

    public CEffectArmara() {
        super(ConstellationsAS.ARMARA);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        spawnDeny.extend(level, pos, properties.getSize(), 2 + RAND.nextInt(5));
        AABB area = getArea(pos, properties);
        if (!properties.isCorrupted()) {
            for (Entity entity : level.getEntitiesOfClass(Entity.class, area, CEffectArmara::canAffect)) {
                pushAway(pos, entity);
            }
        }

        int amplifier = CONFIG.potionAmplifier.get();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, CEffectArmara::canAffect)) {
            if (properties.isCorrupted()) {
                if (entity instanceof Mob) {
                    apply(entity, MobEffects.MOVEMENT_SPEED, amplifier + 4);
                    apply(entity, MobEffects.REGENERATION, amplifier + 4);
                    apply(entity, MobEffects.DAMAGE_RESISTANCE, amplifier + 2);
                    apply(entity, MobEffects.DAMAGE_BOOST, amplifier + 4);
                    apply(entity, MobEffects.WATER_BREATHING, amplifier + 4);
                    apply(entity, MobEffects.DIG_SPEED, amplifier + 4);
                    apply(entity, EffectsAS.EFFECT_DROP_MODIFIER.get(), 5);
                }
            } else if (entity instanceof Mob || entity instanceof Player) {
                EntityUtils.applyPotionEffectAtHalf(entity, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                        30, Math.min(amplifier, 3), true, true));
                if (entity instanceof Player) {
                    EntityUtils.applyPotionEffectAtHalf(entity, new MobEffectInstance(MobEffects.ABSORPTION,
                            30, amplifier, true, false));
                }
            }
        }
    }

    private static boolean canAffect(@Nonnull Entity entity) {
        return entity.isAlive() && !entity.getType().is(TagsAS.EntityTypes.TECHNICAL);
    }

    private static void pushAway(@Nonnull BlockPos pos, @Nonnull Entity entity) {
        double towardsX = pos.getX() + 0.5 - entity.getX();
        double towardsZ = pos.getZ() + 0.5 - entity.getZ();
        if (entity instanceof Projectile projectile) {
            double distance = Math.sqrt(towardsX * towardsX + towardsZ * towardsZ);
            if (distance < 1.0E-4) return;
            Vec3 motion = projectile.getDeltaMovement().multiply(0.5, 1, 0.5)
                    .subtract(towardsX / distance * PUSH_STRENGTH, 0, towardsZ / distance * PUSH_STRENGTH);
            projectile.shoot(motion.x, motion.y, motion.z, 1.5F, 0F);
            projectile.hasImpulse = true;
        } else if (entity instanceof Mob mob) {
            mob.knockback(PUSH_STRENGTH, towardsX, towardsZ);
        }
    }

    private static void apply(@Nonnull LivingEntity entity, @Nonnull MobEffect effect, int amplifier) {
        EntityUtils.applyPotionEffectAtHalf(entity, new MobEffectInstance(effect, 100, amplifier));
    }

    @Override
    public void readFromNBT(@Nonnull CompoundTag tag) {
        spawnDeny.readFromNBT(tag);
    }

    @Override
    public void writeToNBT(@Nonnull CompoundTag tag) {
        spawnDeny.writeToNBT(tag);
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class ArmaraConfig extends Config {

        public ForgeConfigSpec.IntValue potionAmplifier;

        ArmaraConfig() {
            super("armara", 16, 2);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            potionAmplifier = builder.comment("Amplifier of the potion effects this ritual provides")
                    .defineInRange("potionAmplifier", 1, 0, 10);
        }
    }
}
