package hellfirepvp.astralsorcery.common.constellation.world;

import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.Random;

/**
 * Per-dimension context holding constellation handler state derived from the world seed.
 * Created by {@link SkyHandler} when a world ticks for the first time.
 *
 * <p>1.16 → 1.20: World → Level.</p>
 */
public class WorldContext {

    private final long seed;
    private final CelestialEventHandler celestialEventHandler;
    private final ActiveCelestialsHandler activeCelestialsHandler;
    private final ConstellationHandler constellationHandler;
    private final DistributionHandler distributionHandler;

    public WorldContext(long seed) {
        this.seed = seed;
        this.celestialEventHandler = new CelestialEventHandler(this);
        this.activeCelestialsHandler = new ActiveCelestialsHandler();
        this.constellationHandler = new ConstellationHandler(this);
        this.distributionHandler = new DistributionHandler(this);
    }

    public long getSeed() {
        return seed;
    }

    @Nonnull
    public Random getRandom() {
        return getRandom(0L);
    }

    @Nonnull
    public Random getRandom(long modifier) {
        return new Random(seed + modifier);
    }

    /** Random that stays the same for the whole current day. */
    @Nonnull
    public Random getDayRandom() {
        return new Random(seed * 31L + constellationHandler.getLastTrackedDay() * 31L);
    }

    /** The constellations in the sky of the current day, with their places. */
    @Nonnull
    public ActiveCelestialsHandler getActiveCelestialsHandler() {
        return activeCelestialsHandler;
    }

    @Nonnull
    public ConstellationHandler getConstellationHandler() {
        return constellationHandler;
    }

    @Nonnull
    public CelestialEventHandler getCelestialEventHandler() {
        return celestialEventHandler;
    }

    @Nonnull
    public DistributionHandler getDistributionHandler() {
        return distributionHandler;
    }

    public void tick(Level level) {
        // Events first: eclipses decide whether special constellations show up
        celestialEventHandler.tick(level);
        constellationHandler.tick(level);
        distributionHandler.tick(level);
    }
}
