/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.auxiliary;

import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncTimeStopZones;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Keeps track of the areas in which the time is stopped. They don't outlast a restart. */
public final class TimeStopController {

    public static final TimeStopController INSTANCE = new TimeStopController();

    private static final int FREEZE_TICKS = 20;

    private final Map<ResourceKey<Level>, List<TimeStopZone>> zones = new HashMap<>();

    private final Map<LivingEntity, Long> frozen = new WeakHashMap<>();

    private TimeStopController() {}

    /**
     * Stops the time around a block.
     *
     * @param excluded the only one it doesn't stop for. Without one, it stops for everything but players.
     */
    public void stopTime(@Nonnull ServerLevel level, @Nonnull BlockPos center, float range, int duration,
                         @Nullable Entity excluded) {
        zones.computeIfAbsent(level.dimension(), key -> new ArrayList<>())
                .add(new TimeStopZone(center.immutable(), range, duration, excluded));
        syncToDimension(level);
    }

    @Nullable
    public TimeStopZone getZoneAt(@Nonnull Level level, @Nonnull BlockPos center) {
        return getZones(level.dimension()).stream().filter(zone -> zone.getCenter().equals(center)).findFirst()
                .orElse(null);
    }

    @Nonnull
    private List<TimeStopZone> getZones(@Nonnull ResourceKey<Level> dimension) {
        return zones.getOrDefault(dimension, List.of());
    }

    /** Stops the time of a single entity. Has to be repeated to last longer than a second. */
    public void freeze(@Nonnull LivingEntity entity) {
        frozen.put(entity, entity.level().getGameTime() + FREEZE_TICKS);
    }

    private boolean isFrozen(@Nonnull LivingEntity entity) {
        Long until = frozen.get(entity);
        return until != null && entity.level().getGameTime() < until && TimeStopZone.canBeStopped(entity);
    }

    public boolean isStopped(@Nonnull LivingEntity entity) {
        if (entity.level().isClientSide()) return false;
        if (!frozen.isEmpty() && isFrozen(entity)) return true;
        for (TimeStopZone zone : getZones(entity.level().dimension())) {
            if (zone.contains(entity.position()) && zone.affects(entity)) return true;
        }
        return false;
    }

    public boolean isStopped(@Nonnull BlockEntity tile) {
        if (zones.isEmpty() || !(tile.getLevel() instanceof ServerLevel level)) return false;
        for (TimeStopZone zone : getZones(level.dimension())) {
            if (zone.contains(Vec3.atLowerCornerOf(tile.getBlockPos()))) {
                return !TileAcceleration.isBlacklisted(tile);
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onKnockBack(@Nonnull LivingKnockBackEvent event) {
        if (isStopped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingTick(@Nonnull LivingEvent.LivingTickEvent event) {
        if (isStopped(event.getEntity())) {
            event.setCanceled(true);
            tickStopped(event.getEntity());
        }
    }

    /** What still has to happen for an entity without looking broken. */
    private static void tickStopped(@Nonnull LivingEntity entity) {
        entity.hurtTime = Math.max(0, entity.hurtTime - 1);
        entity.invulnerableTime = Math.max(0, entity.invulnerableTime - 1);
        entity.setOldPosAndRot();
        entity.oAttackAnim = entity.attackAnim;
        entity.yBodyRotO = entity.yBodyRot;
        entity.yHeadRotO = entity.yHeadRot;
        entity.walkDistO = entity.walkDist;
        entity.travel(Vec3.ZERO);
        if (entity instanceof EnderDragon dragon
                && dragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.HOLDING_PATTERN) {
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        }
    }

    @SubscribeEvent
    public void onServerTick(@Nonnull TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || zones.isEmpty()) return;
        for (ResourceKey<Level> dimension : List.copyOf(zones.keySet())) {
            List<TimeStopZone> inDimension = zones.get(dimension);
            if (inDimension.removeIf(zone -> !zone.tick())) {
                if (inDimension.isEmpty()) {
                    zones.remove(dimension);
                }
                ServerLevel level = event.getServer().getLevel(dimension);
                if (level != null) {
                    syncToDimension(level);
                }
            }
        }
    }

    @SubscribeEvent
    public void onLevelUnload(@Nonnull LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            zones.remove(level.dimension());
        }
    }

    @SubscribeEvent
    public void onLogin(@Nonnull PlayerEvent.PlayerLoggedInEvent event) {
        syncToPlayer(event.getEntity());
    }

    @SubscribeEvent
    public void onChangeDimension(@Nonnull PlayerEvent.PlayerChangedDimensionEvent event) {
        syncToPlayer(event.getEntity());
    }

    @SubscribeEvent
    public void onRespawn(@Nonnull PlayerEvent.PlayerRespawnEvent event) {
        syncToPlayer(event.getEntity());
    }

    private void syncToPlayer(@Nonnull Entity player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketChannel.sendToPlayer(new PktSyncTimeStopZones(getZones(player.level().dimension())), serverPlayer);
        }
    }

    private void syncToDimension(@Nonnull ServerLevel level) {
        PacketChannel.sendToDimension(new PktSyncTimeStopZones(getZones(level.dimension())), level);
    }
}
