package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.ShootingStarEffects;
import hellfirepvp.astralsorcery.common.lib.LootAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;

/** A star that falls from the sky and leaves items where it hits the ground. */
public class EntityShootingStar extends ThrowableProjectile {

    private static final EntityDataAccessor<Integer> EFFECT_SEED =
            SynchedEntityData.defineId(EntityShootingStar.class, EntityDataSerializers.INT);
    private static final double MIN_FALL_SPEED = 0.7;
    private static final int MAX_AGE = 200;

    public EntityShootingStar(EntityType<? extends EntityShootingStar> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            this.entityData.set(EFFECT_SEED, random.nextInt());
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(EFFECT_SEED, 0);
    }

    /** Decides the color. */
    public int getEffectSeed() {
        return this.entityData.get(EFFECT_SEED);
    }

    @Override
    public void tick() {
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(motion.x, Math.min(-MIN_FALL_SPEED, motion.y), motion.z);
        super.tick();
        if (level().isClientSide()) {
            ShootingStarEffects.play(this);
        } else if (!isRemoved()) {
            if (isInWater()) {
                impact(position());
            } else if (tickCount >= MAX_AGE) {
                discard();
            }
        }
    }

    @Override
    protected boolean canHitEntity(@Nonnull Entity target) {
        return false;
    }

    @Override
    protected void onHitBlock(@Nonnull BlockHitResult result) {
        super.onHitBlock(result);
        impact(result.getLocation());
    }

    private void impact(@Nonnull Vec3 pos) {
        if (!(level() instanceof ServerLevel level)) return;
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, pos)
                .create(LootContextParamSets.CHEST);
        for (ItemStack drop : level.getServer().getLootData()
                .getLootTable(LootAS.STARFALL_SHOOTING_STAR_REWARD).getRandomItems(params)) {
            ItemEntity item = new ItemEntity(level, pos.x, pos.y + 0.5, pos.z, drop);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        BlockPos at = BlockPos.containing(pos);
        PacketChannel.sendToAllTracking(
                new PktPlayEffect(PktPlayEffect.EffectType.SHOOTING_STAR_IMPACT, at), level, at);
        discard();
    }

    @Override
    protected void readAdditionalSaveData(@Nonnull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("effectSeed")) {
            this.entityData.set(EFFECT_SEED, tag.getInt("effectSeed"));
        }
    }

    @Override
    protected void addAdditionalSaveData(@Nonnull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("effectSeed", getEffectSeed());
    }
}
