package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.config.registry.EntityTransmutationRegistry;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomPositionGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/** Spawns animals by day and monsters by night. Corrupted, it transforms creatures. */
public class CEffectPelotrio extends PositionListEffect<CEffectPelotrio.SpawnPoint> {

    private static final int SPAWN_COUNT = 10;
    private static final int SPAWN_EVENT = LevelEvent.PARTICLES_MOBBLOCK_SPAWN;

    public static final PelotrioConfig CONFIG = new PelotrioConfig();

    public CEffectPelotrio() {
        super(ConstellationsAS.PELOTRIO, CONFIG.maxAmount.get(), new BlockRandomPositionGenerator());
    }

    @Nullable
    @Override
    protected SpawnPoint createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).above();
        MobCategory category = DayTimeHelper.isNight(level) ? MobCategory.MONSTER : MobCategory.CREATURE;
        List<MobSpawnSettings.SpawnerData> spawns =
                level.getBiome(surface).value().getMobSettings().getMobs(category).unwrap();
        if (spawns.isEmpty()) return null;
        EntityType<?> type = spawns.get(RAND.nextInt(spawns.size())).type;
        return createMob(level, surface, type) != null ? new SpawnPoint(surface, type) : null;
    }

    /** What is about to spawn depends on the time of day. */
    @Nullable
    @Override
    protected SpawnPoint recreateElement(@Nonnull BlockPos pos) {
        return null;
    }

    /** @return null if the mob has no space there or isn't allowed to spawn */
    @Nullable
    private static Mob createMob(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull EntityType<?> type) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (type.getCategory() == MobCategory.MISC || !type.canSummon() || !level.getWorldBorder().isWithinBounds(pos)
                || !level.noCollision(type.getAABB(x, pos.getY(), z))
                || !(type.create(level) instanceof Mob mob)) {
            return null;
        }
        mob.addTag(ConstellationEffectRegistry.ENTITY_TAG_LUCERNA_SKIP_ENTITY);
        mob.moveTo(x, pos.getY() + 0.5, z, RAND.nextFloat() * 360F, 0F);
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.SPAWNER, null);
        MinecraftForge.EVENT_BUS.post(check);
        return check.getResult() == Event.Result.DENY || !mob.checkSpawnObstruction(level) ? null : mob;
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, getArea(pos, properties),
                LivingEntity::isAlive);
        if (properties.isCorrupted()) {
            nearby.stream().filter(entity -> RAND.nextInt(300) == 0).forEach(entity -> transmute(level, entity));
            return;
        }
        SpawnPoint spawn = getRandomElementChanced();
        if (spawn != null) {
            sendConstellationPing(level, spawn.getPos());
            if (++spawn.counter >= SPAWN_COUNT) {
                spawn(level, spawn);
                removeElement(spawn);
            }
        }
        if (nearby.size() <= CONFIG.proximityAmount.get() && RAND.nextFloat() < CONFIG.spawnChance.get()) {
            findNewPosition(level, pos, properties);
        }
    }

    private static void transmute(@Nonnull ServerLevel level, @Nonnull LivingEntity entity) {
        LivingEntity transmuted = EntityTransmutationRegistry.INSTANCE.transmuteEntity(level, entity);
        if (transmuted != null) {
            transmuted.addEffect(new MobEffectInstance(EffectsAS.EFFECT_DROP_MODIFIER.get(),
                    MobEffectInstance.INFINITE_DURATION, 1));
            level.addFreshEntity(transmuted);
        }
    }

    private static void spawn(@Nonnull ServerLevel level, @Nonnull SpawnPoint point) {
        if (!level.isLoaded(point.getPos())) return;
        Mob mob = createMob(level, point.getPos(), point.type);
        if (mob == null) return;
        ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(point.getPos()),
                MobSpawnType.SPAWNER, null, null);
        level.addFreshEntityWithPassengers(mob);
        level.levelEvent(SPAWN_EVENT, mob.blockPosition(), 0);
        level.levelEvent(SPAWN_EVENT, mob.blockPosition(), 0);
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    /** Somewhere a mob is about to appear. */
    protected static class SpawnPoint extends Entry {

        private final EntityType<?> type;
        private int counter = 0;

        SpawnPoint(@Nonnull BlockPos pos, @Nonnull EntityType<?> type) {
            super(pos);
            this.type = type;
        }
    }

    public static class PelotrioConfig extends CountConfig {

        public ForgeConfigSpec.DoubleValue spawnChance;
        public ForgeConfigSpec.IntValue proximityAmount;

        PelotrioConfig() {
            super("pelotrio", 12, 0, 5);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            spawnChance = builder.comment("Chance that the ritual looks for a new position to spawn something at")
                    .defineInRange("spawnChance", 0.05, 0, 1);
            proximityAmount = builder.comment("If there are more mobs than this near the ritual, "
                            + "it won't spawn any more")
                    .defineInRange("proximityAmount", 24, 0, 256);
        }
    }
}
