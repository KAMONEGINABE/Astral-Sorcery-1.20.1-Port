package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.starlight.StarlightGraph.LensEntry;
import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarlightGraphTest {

    private static final float DELTA = 0.0001F;
    private static final LensEntry PLAIN = new LensEntry(0F, false);

    private static final BlockPos SOURCE = new BlockPos(0, 64, 0);
    private static final BlockPos A = new BlockPos(5, 64, 0);
    private static final BlockPos B = new BlockPos(10, 64, 0);
    private static final BlockPos C = new BlockPos(10, 64, 5);
    private static final BlockPos END = new BlockPos(15, 64, 0);

    private final StarlightGraph graph = new StarlightGraph();

    private void assertEndpoints(Map<BlockPos, Float> expected) {
        Map<BlockPos, Float> actual = graph.getChain(SOURCE).endpoints();
        assertEquals(expected.keySet(), actual.keySet());
        expected.forEach((pos, share) -> assertEquals(share, actual.get(pos), DELTA));
    }

    @Test
    void lensesPassAllStarlightOn() {
        graph.setLens(A, PLAIN);
        graph.addLink(SOURCE, A, true);
        graph.addLink(A, END, true);
        assertEndpoints(Map.of(END, 1F));
        assertEquals(Set.of(new TransmissionLink(SOURCE, A), new TransmissionLink(A, END)),
                graph.getChain(SOURCE).links());
    }

    @Test
    void starlightIsSplitEvenlyAndJoinsAgain() {
        graph.setLens(A, PLAIN);
        graph.setLens(B, PLAIN);
        graph.addLink(SOURCE, A, true);
        graph.addLink(SOURCE, B, true);
        graph.addLink(A, END, true);
        graph.addLink(B, END, true);
        graph.addLink(B, C, true);
        assertEndpoints(Map.of(END, 0.75F, C, 0.25F));
    }

    @Test
    void blockedLinksWasteTheirShare() {
        graph.addLink(SOURCE, A, true);
        graph.addLink(SOURCE, B, false);
        assertEndpoints(Map.of(A, 0.5F));
    }

    @Test
    void coloredLensesUseUpStarlight() {
        graph.setLens(A, new LensEntry(0.25F, false));
        graph.addLink(SOURCE, A, true);
        graph.addLink(A, END, true);
        assertEndpoints(Map.of(END, 0.75F));
        assertEquals(0.25F, graph.getChain(SOURCE).lensEffects().get(A), DELTA);
    }

    @Test
    void circlesEnd() {
        graph.setLens(A, PLAIN);
        graph.setLens(B, PLAIN);
        graph.addLink(SOURCE, A, true);
        graph.addLink(A, B, true);
        graph.addLink(B, A, true);
        graph.addLink(B, END, true);
        assertEndpoints(Map.of(END, 0.5F));
    }

    @Test
    void spectralLensIgnoresBlocks() {
        graph.setLens(A, PLAIN);
        graph.addLink(SOURCE, A, true);
        graph.addLink(A, END, false);
        assertEndpoints(Map.of());
        graph.setLens(A, new LensEntry(0.3F, true));
        assertEndpoints(Map.of(END, 0.7F));
        graph.setLens(A, PLAIN);
        assertEndpoints(Map.of());
    }

    @Test
    void onlyLinksNearTheChangeAreCheckedAgain() {
        graph.addLink(SOURCE, END, true);
        assertFalse(graph.recheckLinksAround(SOURCE.offset(0, 30, 0), (from, to) -> false));
        assertEndpoints(Map.of(END, 1F));
        assertTrue(graph.recheckLinksAround(A, (from, to) -> false));
        assertEndpoints(Map.of());
        assertTrue(graph.recheckLinksAround(A, (from, to) -> true));
        assertEndpoints(Map.of(END, 1F));
    }

    @Test
    void brokenLensKeepsOnlyLinksToIt() {
        graph.setLens(A, PLAIN);
        graph.addLink(SOURCE, A, true);
        graph.addLink(A, END, true);
        graph.removeNode(A);
        assertEquals(1, graph.getLinkCount());
        assertEndpoints(Map.of(A, 1F));
        assertTrue(graph.removeLink(SOURCE, A));
        assertFalse(graph.removeLink(SOURCE, A));
        assertEndpoints(Map.of());
    }

    @Test
    void sourcesCloseToEachOtherGiveLess() {
        StarlightSource source = graph.addSource(SOURCE);
        assertEquals(1.0, source.getDistanceMultiplier(), DELTA);
        graph.addSource(SOURCE.offset(4, 0, 0));
        assertEquals(0.25, source.getDistanceMultiplier(), DELTA);
        assertEquals(SOURCE.offset(4, 0, 0), source.getClosestSource());
        graph.removeNode(SOURCE.offset(4, 0, 0));
        assertEquals(1.0, source.getDistanceMultiplier(), DELTA);
        assertNull(source.getClosestSource());
    }

    @Test
    void savedGraphIsTheSame() {
        graph.addSource(SOURCE);
        graph.setLens(A, new LensEntry(0.3F, true));
        graph.addLink(SOURCE, A, true);
        graph.addLink(SOURCE, C, false);
        graph.addLink(A, END, false);

        StarlightGraph loaded = StarlightGraph.loadFromNBT(graph.saveToNBT(new CompoundTag()));
        assertEquals(1, loaded.getSources().size());
        assertEquals(graph.getLens(A), loaded.getLens(A));
        assertEquals(graph.getLinkCount(), loaded.getLinkCount());
        assertEquals(graph.getChain(SOURCE), loaded.getChain(SOURCE));
    }
}
