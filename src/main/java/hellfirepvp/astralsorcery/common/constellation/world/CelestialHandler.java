/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.world;

import hellfirepvp.astralsorcery.common.base.MoonPhase;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;

/**
 * Starlight multiplier of the current time, weather and moon, and access to the sky's constellations
 * (see {@link WorldContext} for how those are determined).
 */
public class CelestialHandler {

    // ========================================================================
    // Starlight distribution factor
    // ========================================================================

    /**
     * Calculates the overall starlight distribution factor for the given level.
     * Accounts for time of day, weather, and moon phase.
     *
     * @param level the level to calculate for
     * @return starlight multiplier [0.0 - 1.4] (can exceed 1.0 on full moon clear nights)
     */
    public static float getStarlightDistributionFactor(@Nonnull Level level) {
        float timeFactor = getTimeOfDayFactor(level);
        float weatherFactor = getWeatherFactor(level);
        float moonFactor = getMoonPhaseFactor(level);

        return timeFactor * weatherFactor * moonFactor;
    }

    /**
     * Base multiplier from time of day.
     * Night=1.0, Day=daytimeStarlightFraction (0.0 if allowDaytimeCollection=false), Twilight=interpolated.
     */
    public static float getTimeOfDayFactor(@Nonnull Level level) {
        CommonConfig cfg = CommonConfig.CONFIG;
        float dayFactor = cfg.allowDaytimeCollection.get()
                ? cfg.daytimeStarlightFraction.get().floatValue()
                : 0.0f;

        return dayFactor + (1.0f - dayFactor) * DayTimeHelper.getCurrentDaytimeDistribution(level);
    }

    /**
     * Weather penalty factor. Clear=1.0; rain/thunder read from config.
     */
    public static float getWeatherFactor(@Nonnull Level level) {
        CommonConfig cfg = CommonConfig.CONFIG;
        if (level.isThundering()) {
            return cfg.thunderStarlightPenalty.get().floatValue();
        } else if (level.isRaining()) {
            return cfg.rainStarlightPenalty.get().floatValue();
        }
        return 1.0f;
    }

    /**
     * Moon phase bonus/penalty. Full moon uses config value; other phases are fixed.
     */
    public static float getMoonPhaseFactor(@Nonnull Level level) {
        MoonPhase phase = MoonPhase.fromWorld(level);
        float fullMoonBonus = CommonConfig.CONFIG.fullMoonBonus.get().floatValue();
        return switch (phase) {
            case FULL -> fullMoonBonus;
            case WANING_3_4, WAXING_3_4 -> 1.0f + (fullMoonBonus - 1.0f) * 0.5f;
            case NEW -> 0.8f;
            case WANING_1_4, WAXING_1_4 -> 0.9f;
            default -> 1.0f;
        };
    }

    // ========================================================================
    // Constellation visibility
    // ========================================================================

    /**
     * The constellations in the sky of the current day. They follow from the world seed and the moon phase,
     * so server and clients agree on them. Empty as long as a client doesn't know the seed.
     */
    @Nonnull
    public static Collection<IConstellation> getVisibleConstellations(@Nonnull Level level) {
        WorldContext ctx = SkyHandler.getContext(level);
        return ctx == null ? List.of() : ctx.getActiveCelestialsHandler().getActiveConstellations();
    }

    public static boolean isConstellationVisible(@Nonnull Level level, @Nonnull IConstellation constellation) {
        return DayTimeHelper.isNight(level) && getVisibleConstellations(level).contains(constellation);
    }

    // ========================================================================
    // Constellation-specific starlight bonus
    // ========================================================================

    /**
     * Calculates the starlight bonus multiplier when a collector crystal is
     * attuned to a constellation that is currently visible.
     * Active constellation = 1.5x, inactive = 1.0x (no bonus).
     *
     * @param level                the level
     * @param attunedConstellation the crystal's attuned constellation, or null
     * @return bonus multiplier [1.0 - 1.5]
     */
    public static float getAttunementBonus(@Nonnull Level level,
                                            @Nullable ResourceLocation attunedConstellation) {
        if (attunedConstellation == null) {
            return 1.0f;
        }
        IConstellation constellation = ConstellationRegistry.getConstellation(attunedConstellation);
        if (constellation == null) {
            return 1.0f;
        }
        if (isConstellationVisible(level, constellation)) {
            return 1.5f;
        }
        return 1.0f;
    }
}
