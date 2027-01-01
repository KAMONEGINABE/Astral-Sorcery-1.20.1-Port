/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.DamageTypesAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktLightning;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.util.DamageSourceUtil;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import hellfirepvp.astralsorcery.common.util.world.ChunkUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/** A light that flies around on its own, or follows and defends the wearer of a mantle of Bootes. */
public class EntityFlare extends FlyingMob {

    private static final int WANDER_RANGE = 31;
    private static final int AMBIENT_LIFETIME = 600;
    private static final int NO_ENTITY = -1;

    private int entityAge = 0;
    private boolean ambient = false;
    private int followedEntity = NO_ENTITY;
    @Nullable
    private Vec3 moveTarget = null;

    public EntityFlare(EntityType<? extends EntityFlare> type, Level level) {
        super(type, level);
    }

    @Nonnull
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0);
    }

    /** Sometimes has a flare appear near a block in the night. */
    public static void spawnAmbientFlare(@Nonnull ServerLevel level, @Nonnull BlockPos near, int radius, int height) {
        RandomSource random = level.getRandom();
        int chance = CommonConfig.CONFIG.flareAmbientSpawnChance.get();
        if (chance <= 0 || random.nextInt(chance) != 0
                || random.nextFloat() >= DayTimeHelper.getCurrentDaytimeDistribution(level)) {
            return;
        }
        BlockPos pos = near.offset(random.nextInt(radius * 2 + 1) - radius,
                height > 0 ? 1 + random.nextInt(height) : 0, random.nextInt(radius * 2 + 1) - radius);
        ChunkUtils.executeWithChunk(level, pos, () -> {
            EntityFlare flare = EntityTypesAS.FLARE.get().create(level);
            if (flare != null && level.isEmptyBlock(pos)) {
                flare.setPos(Vec3.atCenterOf(pos));
                flare.setAmbient(true);
                level.addFreshEntity(flare);
            }
        });
    }

    public void setAmbient(boolean ambient) {
        this.ambient = ambient;
    }

    public boolean isAmbient() {
        return ambient;
    }

    public void setFollowed(@Nonnull LivingEntity entity) {
        followedEntity = entity.getId();
    }

    @Nullable
    public LivingEntity getFollowed() {
        return followedEntity != NO_ENTITY && level().getEntity(followedEntity) instanceof LivingEntity entity
                && entity.isAlive() ? entity : null;
    }

    @Override
    public void tick() {
        super.tick();
        entityAge++;
        if (level().isClientSide()) {
            tickClient();
            return;
        }
        if (ambient && entityAge > AMBIENT_LIFETIME && random.nextInt(AMBIENT_LIFETIME) == 0) {
            fade();
        }
        if (!isAlive()) return;
        if (CommonConfig.CONFIG.flareAttackBats.get()) {
            killNearby(Bat.class);
        }
        if (CommonConfig.CONFIG.flareAttackPhantoms.get()) {
            killNearby(Phantom.class);
        }
        if (ambient) {
            wander();
        } else if (getTarget() != null) {
            pursue(getTarget());
        } else {
            follow();
        }
        if (!isAlive()) return;
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && distanceTo(target) < 10 && random.nextInt(40) == 0) {
            DamageUtil.shotgunAttack(target, entity -> strike(entity, 2F + random.nextFloat() * 2F));
        }
        moveToTarget();
    }

    private void fade() {
        hurt(DamageSourceAS.stellar(level()), 1F);
    }

    private void killNearby(@Nonnull Class<? extends LivingEntity> type) {
        if (random.nextInt(30) != 0) return;
        LivingEntity closest = EntityUtils.getClosestEntity(level(), type, getBoundingBox().inflate(10),
                Vector3.atEntityCenter(this));
        if (closest != null) {
            strike(closest, 100F);
        }
    }

    private void wander() {
        if (moveTarget != null && moveTarget.distanceTo(position()) < 5) {
            moveTarget = null;
        }
        if (moveTarget != null || random.nextInt(150) != 0) return;
        BlockPos next = blockPosition().offset(wanderOffset(), wanderOffset(), wanderOffset());
        Vec3 target = Vec3.atLowerCornerOf(next);
        if (isInHeight(next.getY()) && target.distanceTo(position()) >= 5) {
            ChunkUtils.executeWithChunk(level(), next, () -> moveTarget = target);
        }
    }

    private int wanderOffset() {
        return random.nextInt(WANDER_RANGE) * (random.nextBoolean() ? 1 : -1);
    }

    private boolean isInHeight(double y) {
        return y > level().getMinBuildHeight() + 1 && y < level().getMaxBuildHeight() - 2;
    }

    private void pursue(@Nonnull LivingEntity target) {
        LivingEntity followed = getFollowed();
        if (!target.isAlive() || followed != null && followed.distanceTo(this) > 30) {
            setTarget(null);
            return;
        }
        Vec3 above = target.position().add(0, target.getBbHeight() / 2 + 1.5, 0);
        moveTarget = isInHeight(above.y) && above.distanceTo(position()) >= 3 ? above : null;
    }

    private void follow() {
        LivingEntity followed = getFollowed();
        if (followed == null || ItemMantle.getEffect(followed, ConstellationsAS.BOOTES) == null) {
            fade();
            return;
        }
        Vec3 above = followed.position().add(0, followed.getBbHeight() / 2 + 2.5, 0);
        moveTarget = above.distanceTo(position()) >= 2 ? above : null;
    }

    private void moveToTarget() {
        if (moveTarget == null) return;
        Vec3 motion = getDeltaMovement();
        Vec3 wanted = new Vec3(Math.signum(moveTarget.x - getX()) * 0.5, Math.signum(moveTarget.y - getY()) * 0.7,
                Math.signum(moveTarget.z - getZ()) * 0.5);
        setDeltaMovement(motion.add(wanted.subtract(motion).scale(ambient ? 0.01 : 0.025)));
        zza = 0.2F;
    }

    private void strike(@Nonnull LivingEntity target, float damage) {
        if (!(level() instanceof ServerLevel level)) return;
        target.hurt(DamageSourceUtil.withEntityDirect(level, DamageTypesAS.STELLAR, this), damage);
        PacketChannel.sendToNearby(new PktLightning(getCenter(), target.position().add(0, target.getBbHeight() / 2, 0),
                ColorsAS.EFFECT_LIGHTNING.getRGB()), level, blockPosition(), 32);
    }

    @Nonnull
    private Vec3 getCenter() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    @OnlyIn(Dist.CLIENT)
    private void tickClient() {
        if (random.nextBoolean()) {
            EffectHelper.sparkle(getCenter().add(spread(0.2), spread(0.2), spread(0.2)), randomColor(),
                    0.15F + random.nextFloat() * 0.1F, 40);
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        if (!isDeadOrDying()) return;
        playBurstRing(0.3, 10);
        playBurstRing(0.8, 20);
        for (int i = 0; i < 10; i++) {
            Vec3 motion = Vector3.random().multiply(0.05).toVec3();
            EffectHelper.sparkle(getCenter().add(spread(0.15), spread(0.15), spread(0.15)), randomColor(),
                            0.25F + random.nextFloat() * 0.1F, 40 + random.nextInt(40))
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void playBurstRing(double radius, int amount) {
        Vector3 axis = Vector3.random();
        axis.setY(Math.abs(axis.getY()));
        Vector3 radial = axis.clone().perpendicular().normalize().multiply(radius);
        for (int i = 0; i < amount; i++) {
            Vec3 offset = radial.clone().rotate(Math.PI * 2 * i / amount, axis).toVec3();
            EffectHelper.sparkle(getCenter().add(offset).add(Vector3.random().multiply(0.45).toVec3()), randomColor(),
                    0.1F + random.nextFloat() * 0.25F, 30 + random.nextInt(40));
        }
    }

    @Nonnull
    private Color randomColor() {
        return random.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE;
    }

    private double spread(double size) {
        return random.nextFloat() * size * (random.nextBoolean() ? 1 : -1);
    }

    @Override
    public void push(@Nonnull Entity entity) {
        if (!(entity instanceof Player)) {
            super.push(entity);
        }
    }

    @Override
    protected void doPush(@Nonnull Entity entity) {
        if (!(entity instanceof Player)) {
            super.doPush(entity);
        }
    }

    /** Any damage is deadly. */
    @Override
    protected void actuallyHurt(@Nonnull DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        setHealth(0F);
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(@Nonnull DamageSource source) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide()) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(@Nonnull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AS_entityAge", entityAge);
        tag.putBoolean("AS_ambient", ambient);
    }

    @Override
    public void readAdditionalSaveData(@Nonnull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityAge = tag.getInt("AS_entityAge");
        ambient = tag.getBoolean("AS_ambient");
    }
}
