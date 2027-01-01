package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.event.helper.EventHelperSpawnDeny;
import hellfirepvp.astralsorcery.common.util.block.WorldBlockPos;
import hellfirepvp.astralsorcery.common.util.tick.TickTokenMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nonnull;

/** The area in which a ritual keeps mobs from spawning. Lasts a little longer than the ritual. */
class SpawnDenyRegion {

    private static final int MAX_TIMEOUT = 400;
    private static final String TAG_TIMEOUT = "rememberedTimeout";

    private int timeout = 0;

    void extend(@Nonnull ServerLevel level, @Nonnull BlockPos pos, double size, int ticks) {
        WorldBlockPos at = WorldBlockPos.wrapServer(level, pos);
        TickTokenMap.SimpleTickToken<Double> region = EventHelperSpawnDeny.spawnDenyRegions.get(at);
        timeout = Math.min(MAX_TIMEOUT, (region != null ? region.getRemainingTimeout() : timeout) + ticks);
        if (region != null) {
            region.setValue(size);
            region.setTimeout(timeout);
        } else {
            EventHelperSpawnDeny.spawnDenyRegions.put(at, new TickTokenMap.SimpleTickToken<>(size, timeout));
        }
    }

    void readFromNBT(@Nonnull CompoundTag tag) {
        timeout = tag.getInt(TAG_TIMEOUT);
    }

    void writeToNBT(@Nonnull CompoundTag tag) {
        tag.putInt(TAG_TIMEOUT, timeout);
    }
}
