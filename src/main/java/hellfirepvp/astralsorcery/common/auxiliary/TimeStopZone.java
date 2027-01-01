/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.auxiliary;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** A sphere in which time doesn't pass for living things and machines. */
public class TimeStopZone {

    private static final int NO_ENTITY = -1;

    private final BlockPos center;
    private final float range;
    private final boolean affectsPlayers;
    private final int excludedEntity;
    private int ticksLeft;

    /** @param excluded the one that isn't affected, and for whom players are affected as well */
    public TimeStopZone(@Nonnull BlockPos center, float range, int duration, @Nullable Entity excluded) {
        this(center, range, excluded != null, excluded != null ? excluded.getId() : NO_ENTITY);
        this.ticksLeft = duration;
    }

    private TimeStopZone(@Nonnull BlockPos center, float range, boolean affectsPlayers, int excludedEntity) {
        this.center = center;
        this.range = range;
        this.affectsPlayers = affectsPlayers;
        this.excludedEntity = excludedEntity;
    }

    @Nonnull
    public BlockPos getCenter() {
        return center;
    }

    public float getRange() {
        return range;
    }

    public void setTicksLeft(int ticks) {
        ticksLeft = ticks;
    }

    /** @return false once the time passes again */
    boolean tick() {
        return --ticksLeft > 0;
    }

    public boolean contains(@Nonnull Vec3 pos) {
        return pos.distanceToSqr(Vec3.atLowerCornerOf(center)) <= range * range;
    }

    /** Whether the time stops for that entity, wherever it is. */
    public boolean affects(@Nonnull LivingEntity entity) {
        return canBeStopped(entity) && entity.getId() != excludedEntity
                && (affectsPlayers || !(entity instanceof Player));
    }

    private static boolean canBeStopped(@Nonnull LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof EnderDragon dragon
                && dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING);
    }

    public void write(@Nonnull FriendlyByteBuf buf) {
        buf.writeBlockPos(center);
        buf.writeFloat(range);
        buf.writeBoolean(affectsPlayers);
        buf.writeVarInt(excludedEntity);
    }

    @Nonnull
    public static TimeStopZone read(@Nonnull FriendlyByteBuf buf) {
        return new TimeStopZone(buf.readBlockPos(), buf.readFloat(), buf.readBoolean(), buf.readVarInt());
    }
}
