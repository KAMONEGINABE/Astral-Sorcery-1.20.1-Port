/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.world;

import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/** How much it is night, following the configured day length. */
public final class DayTimeHelper {

    private DayTimeHelper() {}

    /**
     * 0 during the day, 1 during the night. Rises over a seventh of a day after sunset and falls the same way
     * before sunrise.
     */
    public static float getCurrentDaytimeDistribution(@Nonnull Level level) {
        return getDaytimeDistribution(level.getDayTime(), CommonConfig.CONFIG.dayLength.get());
    }

    static float getDaytimeDistribution(long worldTime, int dayLength) {
        float halfDay = dayLength / 2F;
        float transition = dayLength / 7F;
        float time = Math.floorMod(worldTime, dayLength);
        if (time < halfDay) {
            return 0F;
        }
        return Math.min(1F, Math.min(time - halfDay, dayLength - time) / transition);
    }

    public static boolean isNight(@Nonnull Level level) {
        return getCurrentDaytimeDistribution(level) >= 0.55F;
    }

    public static boolean isDay(@Nonnull Level level) {
        return getCurrentDaytimeDistribution(level) <= 0.05F;
    }
}
