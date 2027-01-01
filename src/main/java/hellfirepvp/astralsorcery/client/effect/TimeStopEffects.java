/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.auxiliary.TileAcceleration;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopZone;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/** Shows where the time is stopped. */
@OnlyIn(Dist.CLIENT)
public final class TimeStopEffects {

    public static final TimeStopEffects INSTANCE = new TimeStopEffects();
    private static final RandomSource RAND = RandomSource.create();

    private List<TimeStopZone> zones = List.of();

    private TimeStopEffects() {}

    public void setZones(@Nonnull List<TimeStopZone> zones) {
        this.zones = zones;
    }

    @SubscribeEvent
    public void onLogout(@Nonnull ClientPlayerNetworkEvent.LoggingOut event) {
        zones = List.of();
    }

    @SubscribeEvent
    public void onClientTick(@Nonnull TickEvent.ClientTickEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.phase == TickEvent.Phase.END && level != null && !Minecraft.getInstance().isPaused()) {
            zones.forEach(zone -> play(level, zone));
        }
    }

    private static void play(@Nonnull ClientLevel level, @Nonnull TimeStopZone zone) {
        float range = zone.getRange();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(zone.getCenter()).inflate(range),
                entity -> zone.contains(entity.position()) && zone.affects(entity))) {
            if (RAND.nextInt(3) == 0) {
                sparkle(new Vec3(entity.getRandomX(0.5), entity.getRandomY(), entity.getRandomZ(0.5)));
            }
        }
        playAtMachines(level, zone);
        for (int i = 0; i < 10; i++) {
            sparkle(randomPos(zone));
        }
        if (RAND.nextInt(4) == 0) {
            Vec3 from = randomPos(zone);
            Vec3 to = randomPos(zone);
            if (from.distanceTo(to) > 10) {
                to = from.add(to.subtract(from).normalize().scale(10));
            }
            EffectHelper.lightning(from, to, Color.WHITE, 8, 0.4F, 12);
        }
    }

    private static void playAtMachines(@Nonnull ClientLevel level, @Nonnull TimeStopZone zone) {
        BlockPos center = zone.getCenter();
        int range = (int) Math.ceil(zone.getRange());
        ChunkPos.rangeClosed(new ChunkPos(center.offset(-range, 0, -range)),
                new ChunkPos(center.offset(range, 0, range))).forEach(pos ->
                level.getChunk(pos.x, pos.z).getBlockEntities().values().stream()
                        .filter(tile -> zone.contains(Vec3.atLowerCornerOf(tile.getBlockPos())))
                        .filter(tile -> !TileAcceleration.isBlacklisted(tile))
                        .forEach(tile -> sparkle(Vec3.atLowerCornerOf(tile.getBlockPos())
                                .add(RAND.nextFloat(), RAND.nextFloat(), RAND.nextFloat()))));
    }

    @Nonnull
    private static Vec3 randomPos(@Nonnull TimeStopZone zone) {
        return Vector3.random().normalize().multiply(RAND.nextFloat() * zone.getRange()).toVec3()
                .add(Vec3.atLowerCornerOf(zone.getCenter()));
    }

    private static void sparkle(@Nonnull Vec3 pos) {
        EffectHelper.sparkle(pos, Color.WHITE, 0.3F + RAND.nextFloat() * 0.5F, 40 + RAND.nextInt(20));
    }
}
