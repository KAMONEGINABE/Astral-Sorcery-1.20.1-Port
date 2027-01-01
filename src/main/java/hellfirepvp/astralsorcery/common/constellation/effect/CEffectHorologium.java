package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.auxiliary.TileAcceleration;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopController;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopZone;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomProximityPositionGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Speeds up the machines around it. Corrupted, it stops everything but players. */
public class CEffectHorologium extends PositionListEffect<PositionListEffect.Entry> {

    private static final int FREEZE_DURATION = 100;
    private static final long MAX_TICK_TIME_NS = 80_000L;

    public static final CountConfig CONFIG = new CountConfig("horologium", 6, 3, 32);

    public CEffectHorologium() {
        super(ConstellationsAS.HOROLOGIUM, CONFIG.maxAmount.get(), new BlockRandomProximityPositionGenerator());
    }

    @Nullable
    @Override
    protected Entry createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        return TileAcceleration.canAccelerate(level, pos) ? new Entry(pos) : null;
    }

    @Nonnull
    @Override
    protected Entry recreateElement(@Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        if (properties.isCorrupted()) {
            TimeStopZone zone = TimeStopController.INSTANCE.getZoneAt(level, pos);
            if (zone != null) {
                zone.setTicksLeft(FREEZE_DURATION);
            } else {
                TimeStopController.INSTANCE.stopTime(level, pos, (float) properties.getSize(), FREEZE_DURATION, null);
            }
            return;
        }
        Entry machine = getRandomElementChanced();
        if (machine != null && level.isLoaded(machine.getPos())) {
            if (TileAcceleration.canAccelerate(level, machine.getPos())) {
                sendConstellationPing(level, machine.getPos());
                if (!TileAcceleration.accelerate(level, machine.getPos(), 4 + RAND.nextInt(2), MAX_TICK_TIME_NS)) {
                    removeElement(machine);
                }
            } else {
                removeElement(machine);
            }
        }
        findNewPosition(level, pos, properties).ifRight(at -> sendConstellationPing(level, at));
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }
}
