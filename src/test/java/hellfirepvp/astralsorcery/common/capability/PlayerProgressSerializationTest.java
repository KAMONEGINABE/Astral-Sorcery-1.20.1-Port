package hellfirepvp.astralsorcery.common.capability;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 8 mandatory smoke test: PlayerProgress NBT serialization roundtrip.
 * This test MUST pass before Phase 7 or Phase 9 work begins.
 */
class PlayerProgressSerializationTest {

    @Test
    void testEmptyRoundtrip() {
        PlayerProgress original = new PlayerProgress();
        CompoundTag nbt = original.writeToNBT();
        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(nbt);

        assertEquals(ProgressionTier.DISCOVERY, loaded.getTierReached());
        assertFalse(loaded.wasOnceAttuned());
        assertNull(loaded.getAttunedConstellation());
        assertTrue(loaded.getDiscoveredConstellations().isEmpty());
        assertEquals(0, loaded.getPerkData().getPerkExp());
    }

    @Test
    void testFullDataRoundtrip() {
        PlayerProgress original = new PlayerProgress();
        original.setTierReached(ProgressionTier.CONSTELLATION_CRAFT);
        original.setAttunedConstellation(new ResourceLocation("astralsorcery", "armara"));
        original.discoverConstellation(new ResourceLocation("astralsorcery", "discidia"));
        original.discoverConstellation(new ResourceLocation("astralsorcery", "armara"));
        original.discoverConstellation(new ResourceLocation("astralsorcery", "vicio"));

        // Serialize
        CompoundTag nbt = original.writeToNBT();
        assertNotNull(nbt);

        // Deserialize into a fresh instance
        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(nbt);

        // Verify all fields match
        assertEquals(ProgressionTier.CONSTELLATION_CRAFT, loaded.getTierReached());
        assertTrue(loaded.wasOnceAttuned());
        ResourceLocation loadedAttuned = loaded.getAttunedConstellation();
        assertNotNull(loadedAttuned);
        assertEquals("astralsorcery:armara", loadedAttuned.toString());
        assertEquals(3, loaded.getDiscoveredConstellations().size());
        assertTrue(loaded.hasDiscovered(new ResourceLocation("astralsorcery", "discidia")));
        assertTrue(loaded.hasDiscovered(new ResourceLocation("astralsorcery", "armara")));
        assertTrue(loaded.hasDiscovered(new ResourceLocation("astralsorcery", "vicio")));
        assertFalse(loaded.hasDiscovered(new ResourceLocation("astralsorcery", "evorsio")));
    }

    @Test
    void testCopyFrom() {
        PlayerProgress source = new PlayerProgress();
        source.setTierReached(ProgressionTier.TRAIT_CRAFT);
        source.setAttunedConstellation(new ResourceLocation("astralsorcery", "evorsio"));
        source.discoverConstellation(new ResourceLocation("astralsorcery", "evorsio"));

        PlayerProgress target = new PlayerProgress();
        target.copyFrom(source);

        assertEquals(ProgressionTier.TRAIT_CRAFT, target.getTierReached());
        assertTrue(target.wasOnceAttuned());
        ResourceLocation copiedAttuned = target.getAttunedConstellation();
        assertNotNull(copiedAttuned);
        assertEquals("astralsorcery:evorsio", copiedAttuned.toString());
        assertEquals(1, target.getDiscoveredConstellations().size());
    }

    @Test
    void testInvalidTierOrdinalDefaults() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("tierReached", 999); // Invalid ordinal

        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(nbt);

        assertEquals(ProgressionTier.DISCOVERY, loaded.getTierReached(),
                "Invalid tier ordinal should default to DISCOVERY");
    }

    @Test
    void testDoubleSerializeIdempotent() {
        PlayerProgress original = new PlayerProgress();
        original.setTierReached(ProgressionTier.ATTUNEMENT);
        original.discoverConstellation(new ResourceLocation("astralsorcery", "aevitas"));

        CompoundTag nbt1 = original.writeToNBT();
        PlayerProgress middle = new PlayerProgress();
        middle.readFromNBT(nbt1);
        CompoundTag nbt2 = middle.writeToNBT();
        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(nbt2);

        assertEquals(ProgressionTier.ATTUNEMENT, loaded.getTierReached());
        assertEquals(1, loaded.getDiscoveredConstellations().size());
        assertTrue(loaded.hasDiscovered(new ResourceLocation("astralsorcery", "aevitas")));
    }

    @Test
    void seenConstellationsAreKeptApartFromDiscoveredOnes() {
        ResourceLocation seen = new ResourceLocation("astralsorcery", "discidia");
        ResourceLocation discovered = new ResourceLocation("astralsorcery", "armara");
        PlayerProgress original = new PlayerProgress();
        original.memorizeConstellation(seen);
        original.discoverConstellation(discovered);

        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(original.writeToNBT());
        PlayerProgress respawned = new PlayerProgress();
        respawned.copyFrom(loaded);

        for (PlayerProgress progress : java.util.List.of(loaded, respawned)) {
            assertTrue(progress.hasSeen(seen));
            assertFalse(progress.hasDiscovered(seen));
            assertTrue(progress.hasSeen(discovered));
            assertTrue(progress.hasDiscovered(discovered));
        }
    }

    @Test
    void discoveredConstellationsOfOldSavesCountAsSeen() {
        ResourceLocation armara = new ResourceLocation("astralsorcery", "armara");
        PlayerProgress original = new PlayerProgress();
        original.discoverConstellation(armara);
        net.minecraft.nbt.CompoundTag oldSave = original.writeToNBT();
        oldSave.remove("seenConstellations");

        PlayerProgress loaded = new PlayerProgress();
        loaded.readFromNBT(oldSave);
        assertTrue(loaded.hasSeen(armara));
    }

    @Test
    void respawningKeepsResearchAndSettings() {
        ResourceLocation key = new ResourceLocation("astralsorcery", "some_key");
        PlayerProgress original = new PlayerProgress();
        original.unlockResearch(key);
        original.setUsePerkAbilities(false);

        PlayerProgress respawned = new PlayerProgress();
        respawned.copyFrom(original);
        assertTrue(respawned.hasResearch(key));
        assertFalse(respawned.doPerkAbilities());
    }
}
