package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

import javax.annotation.Nonnull;

/** Keeps mobs from spawning in a wide area. Corrupted, it makes nights longer. */
public class CEffectLucerna extends ConstellationEffect implements ConstellationEffectStatus {

    private static final int TIMEOUT_PER_TICK = 80;

    public static final Config CONFIG = new Config("lucerna", 32, 64);

    private final SpawnDenyRegion spawnDeny = new SpawnDenyRegion();

    public CEffectLucerna() {
        super(ConstellationsAS.LUCERNA);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {}

    @Override
    public void runStatusEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                @Nonnull ConstellationEffectProperties properties) {
        if (!properties.isCorrupted()) {
            spawnDeny.extend(level, pos, properties.getSize(), TIMEOUT_PER_TICK);
        } else if (DayTimeHelper.isNight(level) && RAND.nextBoolean()
                && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            level.setDayTime(level.getDayTime() - 1);
        }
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
}
