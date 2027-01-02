/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.data.config;

import hellfirepvp.astralsorcery.common.data.config.ClientConfig.ParticleAmount;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ParticleAmountTest {

    private static final int TRIES = 10000;

    private static long spawned(ParticleAmount amount) {
        Random random = new Random(1);
        return IntStream.range(0, TRIES).filter(i -> amount.shouldSpawn(random)).count();
    }

    @Test
    void amountsSpawnTheirShare() {
        assertEquals(TRIES, spawned(ParticleAmount.ALL));
        assertEquals(TRIES / 4F, spawned(ParticleAmount.LOWERED), 200);
        assertEquals(TRIES / 10F, spawned(ParticleAmount.MINIMAL), 200);
        assertEquals(0, spawned(ParticleAmount.NONE));
    }

    @Test
    void lessStopsAtNone() {
        assertSame(ParticleAmount.LOWERED, ParticleAmount.ALL.less());
        assertSame(ParticleAmount.NONE, ParticleAmount.NONE.less());
    }
}
