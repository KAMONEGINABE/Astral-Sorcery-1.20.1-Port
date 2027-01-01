/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DayTimeHelperTest {

    @Test
    void risesAfterSunsetAndFallsBeforeSunrise() {
        assertNight(0F, 0, 24000);
        assertNight(0F, 6000, 24000);
        assertNight(0F, 12000, 24000);
        assertNight(0.5F, 13714, 24000);
        assertNight(1F, 18000, 24000);
        assertNight(0.5F, 22286, 24000);
    }

    @Test
    void repeatsEveryDay() {
        assertNight(1F, 24000 + 18000, 24000);
        assertNight(1F, -6000, 24000);
    }

    @Test
    void followsTheConfiguredDayLength() {
        assertNight(0F, 18000, 48000);
        assertNight(1F, 36000, 48000);
    }

    private static void assertNight(float expected, long worldTime, int dayLength) {
        assertEquals(expected, DayTimeHelper.getDaytimeDistribution(worldTime, dayLength), 0.001F);
    }
}
