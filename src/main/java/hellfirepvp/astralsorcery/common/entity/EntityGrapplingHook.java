package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.GrapplingHookEffects;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperDamageCancelling;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** The hook of a grapple wand. It pulls whoever threw it towards the block or the creature that it hits. */
public class EntityGrapplingHook extends ThrowableProjectile {

    private static final EntityDataAccessor<Boolean> PULLING =
            SynchedEntityData.defineId(EntityGrapplingHook.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PULLED_TO =
            SynchedEntityData.defineId(EntityGrapplingHook.class, EntityDataSerializers.INT);

    private static final int NO_ENTITY = -1;
    private static final float THROW_SPEED = 1.5F;
    private static final int MAX_FLIGHT_TICKS = 30;
    private static final int MAX_TICKS_WITHOUT_PROGRESS = 15;
    private static final int DESPAWN_TICKS = 10;
    private static final double PULL_STRENGTH = 0.2;
    private static final double ARRIVAL_DISTANCE = 2;

    /** Counts up once the hook lets go, -1 before. */
    private int despawning = -1;
    /** How much the rope swings. */
    private float slack = 0F;

    private boolean launchedThrower = false;
    private int ticksWithoutProgress = 0;
    private int previousDistance = 0;

    public EntityGrapplingHook(EntityType<? extends EntityGrapplingHook> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public EntityGrapplingHook(@Nonnull Level level, @Nonnull LivingEntity thrower) {
        super(EntityTypesAS.GRAPPLING_HOOK.get(), thrower, level);
        this.noCulling = true;
        Vec3 direction = thrower.getLookAngle();
        shoot(direction.x, direction.y, direction.z, THROW_SPEED, 0F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(PULLING, false);
        this.entityData.define(PULLED_TO, NO_ENTITY);
    }

    public boolean isPulling() {
        return this.entityData.get(PULLING);
    }

    private void setPulling(@Nullable LivingEntity hit) {
        this.entityData.set(PULLING, true);
        this.entityData.set(PULLED_TO, hit == null ? NO_ENTITY : hit.getId());
    }

    /** The creature that the hook is stuck in, null if it is stuck in a block. */
    @Nullable
    public LivingEntity getPulledTo() {
        int id = this.entityData.get(PULLED_TO);
        return id != NO_ENTITY && level().getEntity(id) instanceof LivingEntity living ? living : null;
    }

    public boolean isDespawning() {
        return despawning != -1;
    }

    /** From 0 to 1. */
    public float getDespawnProgress(float partialTick) {
        return Mth.clamp((despawning - (1F - partialTick)) / DESPAWN_TICKS, 0F, 1F);
    }

    private void startDespawning() {
        if (!isDespawning()) {
            despawning = 0;
        }
    }

    @Override
    protected float getGravity() {
        return isPulling() ? 0F : 0.03F;
    }

    @Override
    public void tick() {
        super.tick();
        Entity thrower = getOwner();
        if (thrower == null || !thrower.isAlive() || !isPulling() && tickCount >= MAX_FLIGHT_TICKS) {
            startDespawning();
        }
        if (level().isClientSide()) {
            slack = isPulling() ? slack * 0.7F : slack + 0.02F;
        }
        if (isDespawning()) {
            despawning++;
            if (despawning > DESPAWN_TICKS) {
                discard();
            }
            if (level().isClientSide() && despawning == 3 && !isPulling()) {
                GrapplingHookEffects.playDespawn(this);
            }
        } else if (isAlive() && isPulling()) {
            pull(thrower);
        }
    }

    /** Runs on both sides, as the movement of players is up to their client. */
    private void pull(@Nonnull Entity thrower) {
        double distance = Math.max(0.01, thrower.distanceTo(this));
        LivingEntity pulledTo = getPulledTo();
        if (pulledTo != null) {
            setPos(pulledTo.getX(), pulledTo.getY(), pulledTo.getZ());
        }
        boolean arrived = distance < ARRIVAL_DISTANCE && tickCount > (pulledTo != null ? 60 : 15);
        if (arrived || ticksWithoutProgress > MAX_TICKS_WITHOUT_PROGRESS) {
            startDespawning();
            return;
        }
        thrower.fallDistance = -2F;
        Vec3 pull = position().subtract(thrower.position()).scale(PULL_STRENGTH / distance);
        Vec3 motion = thrower.getDeltaMovement().add(pull.x, pull.y + 0.04, pull.z);
        if (!launchedThrower) {
            motion = motion.add(0, 0.4, 0);
            launchedThrower = true;
        }
        thrower.setDeltaMovement(motion);
        if (thrower instanceof Player player) {
            EventHelperDamageCancelling.markInvulnerableToNextDamage(player, level().damageSources().fall());
        }
        int roughDistance = (int) (distance / 2.5);
        ticksWithoutProgress = roughDistance >= previousDistance ? ticksWithoutProgress + 1 : 0;
        previousDistance = roughDistance;
    }

    @Override
    protected void onHit(@Nonnull HitResult result) {
        Vec3 hit = result.getLocation();
        if (result instanceof EntityHitResult entityHit) {
            if (!(entityHit.getEntity() instanceof LivingEntity living) || living == getOwner()) {
                return;
            }
            setPulling(living);
            hit = hit.add(0, living.getBbHeight() * 3F / 4F, 0);
        } else {
            setPulling(null);
        }
        setDeltaMovement(Vec3.ZERO);
        setPos(hit);
    }

    /** Points from the hook to whoever threw it, relative to the hook. */
    @Nonnull
    public List<Vec3> buildLine(float partialTick) {
        List<Vec3> line = new ArrayList<>();
        Entity thrower = getOwner();
        if (thrower == null) {
            return line;
        }
        Vec3 toThrower = thrower.getPosition(partialTick).subtract(getPosition(partialTick));
        Vec3 end = toThrower.add(0, thrower.getBbHeight() / 4F, 0);
        Vec3 swingEnd = toThrower.add(0, thrower.getBbHeight() / 2F, 0);
        float length = (float) end.length() * 5F;
        int count = (int) length;
        line.add(Vec3.ZERO);
        for (int i = 1; i < count - 1; i++) {
            float at = i * (length / count);
            line.add(swingEnd.scale((double) i / count).add(
                    Mth.sin(at / 10F) * slack, Mth.sin(at / 7F) * slack, Mth.sin(at / 2F) * slack));
        }
        line.add(end);
        return line;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 64 * 64;
        return distance < range * range;
    }
}
