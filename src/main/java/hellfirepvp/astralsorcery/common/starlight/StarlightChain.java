package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import net.minecraft.core.BlockPos;

import javax.annotation.Nonnull;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The ways starlight takes from one source through lenses and prisms.
 *
 * @param links       links that starlight flows along, in the order they are reached
 * @param endpoints   blocks at the end of the ways, with the part of the starlight that arrives there
 * @param lensEffects lenses and prisms with the part of the starlight their colored lens uses up
 */
public record StarlightChain(@Nonnull Set<TransmissionLink> links,
                             @Nonnull Map<BlockPos, Float> endpoints,
                             @Nonnull Map<BlockPos, Float> lensEffects) {

    private static final float MIN_SHARE = 0.001F;

    /** Follows the links of the graph from the source. */
    @Nonnull
    static StarlightChain build(@Nonnull StarlightGraph graph, @Nonnull BlockPos source) {
        StarlightChain chain = new StarlightChain(new LinkedHashSet<>(), new LinkedHashMap<>(), new LinkedHashMap<>());
        chain.follow(graph, source, 1F, new ArrayDeque<>());
        return chain;
    }

    private void follow(@Nonnull StarlightGraph graph, @Nonnull BlockPos pos, float share,
                        @Nonnull Deque<BlockPos> path) {
        if (share <= MIN_SHARE) return;

        StarlightGraph.LensEntry lens = graph.getLens(pos);
        float used = lens == null ? 0F : lens.flowMultiplier();
        if (used > 0F) {
            lensEffects.merge(pos, share * used, Float::sum);
        }

        Collection<StarlightGraph.Link> outgoing = graph.getLinksFrom(pos);
        // Blocked links take their part of the starlight too, it just doesn't arrive
        float next = share * (1F - used) / outgoing.size();
        path.push(pos);
        for (StarlightGraph.Link link : outgoing) {
            if (!link.isOpen()) continue;
            BlockPos to = link.getTo();
            links.add(new TransmissionLink(pos, to));
            if (path.contains(to)) continue;
            if (graph.hasLens(to)) {
                follow(graph, to, next, path);
            } else {
                endpoints.merge(to, next, Float::sum);
            }
        }
        path.pop();
    }
}
