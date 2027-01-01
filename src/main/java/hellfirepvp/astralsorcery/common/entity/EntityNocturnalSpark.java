package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.PowderEffects;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nonnull;
import java.util.List;

/** Thrown nocturnal powder. Puts out the lights around it, and spawns monsters for a while where it lands. */
public class EntityNocturnalSpark extends ThrowableProjectile {

    private static final EntityDataAccessor<Boolean> SPAWNING =
            SynchedEntityData.defineId(EntityNocturnalSpark.class, EntityDataSerializers.BOOLEAN);

    private static final int SPAWN_DURATION = 200;
    private static final int SPAWN_CHANCE = 12;
    private static final int MAX_SPAWN_DISTANCE_SQ = 16;
    private static final int LIGHT_RADIUS = 8;
    private static final int MAX_LIGHT = 3;
    private static final double DUPLICATE_RADIUS = 15;

    private int ticksSpawning = 0;

    public EntityNocturnalSpark(@Nonnull EntityType<? extends EntityNocturnalSpark> type, @Nonnull Level level) {
        super(type, level);
    }

    public EntityNocturnalSpark(@Nonnull Level level, @Nonnull Vec3 pos) {
        super(EntityTypesAS.NOCTURNAL_SPARK.get(), pos.x, pos.y, pos.z, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SPAWNING, false);
    }

    public void setSpawning() {
        setDeltaMovement(Vec3.ZERO);
        this.entityData.set(SPAWNING, true);
    }

    public boolean isSpawning() {
        return this.entityData.get(SPAWNING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) {
            return;
        }
        if (!(level() instanceof ServerLevel level)) {
            PowderEffects.playNocturnalSpark(this);
            return;
        }
        if (tickCount % 5 == 0) {
            removeLights(level);
        }
        if (isSpawning()) {
            if (random.nextInt(SPAWN_CHANCE) == 0) {
                spawnMonster(level);
            }
            level.getEntitiesOfClass(EntityNocturnalSpark.class,
                            new AABB(blockPosition()).inflate(DUPLICATE_RADIUS),
                            spark -> spark != this && spark.isAlive() && spark.isSpawning())
                    .forEach(EntityNocturnalSpark::discard);
            if (++ticksSpawning > SPAWN_DURATION) {
                discard();
            }
        }
    }

    private void removeLights(@Nonnull ServerLevel serverLevel) {
        List<BlockPos> lights = BlockDiscoverer.searchForBlocksAround(serverLevel, blockPosition(), LIGHT_RADIUS,
                (level, pos, state) -> !state.isAir() && state.getLightEmission(level, pos) > MAX_LIGHT
                        && state.getDestroySpeed(level, pos) != -1F);
        for (BlockPos light : lights) {
            if (!BlockUtils.breakBlockWithoutPlayer(serverLevel, light, serverLevel.getBlockState(light),
                    ItemStack.EMPTY, true, true)) {
                serverLevel.removeBlock(light, false);
            }
        }
    }

    /** Any monster of the area, regardless of light and how rare it is. It only needs enough space. */
    private void spawnMonster(@Nonnull ServerLevel level) {
        BlockPos pos = BlockUtils.firstSolidDown(level, blockPosition()).above();
        if (pos.distSqr(blockPosition()) >= MAX_SPAWN_DISTANCE_SQ
                || level.getBlockState(pos).isRedstoneConductor(level, pos)) {
            return;
        }
        List<MobSpawnSettings.SpawnerData> spawns = ForgeEventFactory.getPotentialSpawns(level, MobCategory.MONSTER,
                pos, level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(),
                        MobCategory.MONSTER, pos)).unwrap();
        if (spawns.isEmpty()) {
            return;
        }
        EntityType<?> type = spawns.get(random.nextInt(spawns.size())).type;
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (type.getCategory() == MobCategory.MISC || !type.canSummon() || !level.getWorldBorder().isWithinBounds(pos)
                || !level.noCollision(type.getAABB(at.x, at.y, at.z))
                || !(type.create(level) instanceof Mob mob)) {
            return;
        }
        mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360F, 0F);
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.SPAWNER, null);
        MinecraftForge.EVENT_BUS.post(check);
        if (check.getResult() == Event.Result.DENY) {
            return;
        }
        ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWNER,
                null, null);
        level.addFreshEntityWithPassengers(mob);
    }

    /** Flies through entities. */
    @Override
    protected void onHit(@Nonnull HitResult result) {
        if (result.getType() == HitResult.Type.ENTITY) {
            return;
        }
        setSpawning();
        setPos(result.getLocation());
    }
}
