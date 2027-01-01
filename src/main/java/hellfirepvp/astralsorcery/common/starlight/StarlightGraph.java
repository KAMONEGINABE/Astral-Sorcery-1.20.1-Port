package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * Sources, lenses and links of the starlight network of one dimension.
 *
 * <p>Links belong to the block they start at and may end at any block. They stay when the block
 * at their end is replaced. What a link ends at is only looked at when starlight arrives.</p>
 */
public class StarlightGraph {

    /** A link whose line of sight is blocked doesn't transmit anything. */
    public static class Link {

        @Nonnull
        private final BlockPos to;
        private boolean clear;
        private boolean open;

        private Link(@Nonnull BlockPos to, boolean clear) {
            this.to = to.immutable();
            this.clear = clear;
            this.open = clear;
        }

        @Nonnull
        public BlockPos getTo() {
            return to;
        }

        public boolean isOpen() {
            return open;
        }
    }

    /**
     * @param flowMultiplier part of the starlight the colored lens uses up, 0 without one
     * @param ignoresBlocks  whether the starlight passes through blocks
     */
    public record LensEntry(float flowMultiplier, boolean ignoresBlocks) {}

    @Nonnull
    private final Map<BlockPos, StarlightSource> sources = new LinkedHashMap<>();
    @Nonnull
    private final Map<BlockPos, LensEntry> lenses = new HashMap<>();
    @Nonnull
    private final Map<BlockPos, Map<BlockPos, Link>> links = new HashMap<>();
    @Nonnull
    private final Map<BlockPos, StarlightChain> chains = new HashMap<>();

    // ========================================================================
    // Nodes
    // ========================================================================

    /** Gets the source at the position, adding it if there is none. */
    @Nonnull
    public StarlightSource addSource(@Nonnull BlockPos pos) {
        StarlightSource source = sources.get(pos);
        if (source == null) {
            source = new StarlightSource(pos);
            sources.put(source.getPos(), source);
            updateProximity();
        }
        return source;
    }

    @Nullable
    public StarlightSource getSource(@Nonnull BlockPos pos) {
        return sources.get(pos);
    }

    @Nonnull
    public Collection<StarlightSource> getSources() {
        return Collections.unmodifiableCollection(sources.values());
    }

    private void updateProximity() {
        sources.values().forEach(source -> source.updateProximity(sources.values()));
    }

    /** @return true if anything changed */
    public boolean setLens(@Nonnull BlockPos pos, @Nonnull LensEntry lens) {
        if (lens.equals(lenses.put(pos.immutable(), lens))) return false;
        getLinksFrom(pos).forEach(link -> link.open = link.clear || lens.ignoresBlocks());
        chains.clear();
        return true;
    }

    @Nullable
    public LensEntry getLens(@Nonnull BlockPos pos) {
        return lenses.get(pos);
    }

    public boolean hasLens(@Nonnull BlockPos pos) {
        return lenses.containsKey(pos);
    }

    public int getLensCount() {
        return lenses.size();
    }

    /** Removes a source or lens together with the links it has to others. */
    public void removeNode(@Nonnull BlockPos pos) {
        boolean wasSource = sources.remove(pos) != null;
        lenses.remove(pos);
        links.remove(pos);
        chains.clear();
        if (wasSource) {
            updateProximity();
        }
    }

    // ========================================================================
    // Links
    // ========================================================================

    /**
     * @param clear whether nothing blocks the line of sight between the blocks
     * @return false if there is such a link already
     */
    public boolean addLink(@Nonnull BlockPos from, @Nonnull BlockPos to, boolean clear) {
        Map<BlockPos, Link> outgoing = links.computeIfAbsent(from.immutable(), key -> new LinkedHashMap<>());
        if (outgoing.containsKey(to)) {
            setClear(from, outgoing.get(to), clear);
            return false;
        }
        Link link = new Link(to, clear);
        outgoing.put(link.to, link);
        setClear(from, link, clear);
        chains.clear();
        return true;
    }

    public boolean removeLink(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        Map<BlockPos, Link> outgoing = links.get(from);
        if (outgoing == null || outgoing.remove(to) == null) return false;
        if (outgoing.isEmpty()) {
            links.remove(from);
        }
        chains.clear();
        return true;
    }

    @Nonnull
    public Collection<Link> getLinksFrom(@Nonnull BlockPos from) {
        Map<BlockPos, Link> outgoing = links.get(from);
        return outgoing == null ? List.of() : Collections.unmodifiableCollection(outgoing.values());
    }

    /** Whether nothing blocked the line of sight of a link when it was last looked at. */
    public boolean isClear(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        Link link = links.getOrDefault(from, Map.of()).get(to);
        return link == null || link.clear;
    }

    public int getLinkCount() {
        return links.values().stream().mapToInt(Map::size).sum();
    }

    /**
     * Looks again at the line of sight of all links that the changed block may be in between of.
     *
     * @param isClear tells whether nothing blocks the line of sight between two blocks
     * @return true if anything changed
     */
    public boolean recheckLinksAround(@Nonnull BlockPos changed, @Nonnull BiPredicate<BlockPos, BlockPos> isClear) {
        boolean result = false;
        for (Map.Entry<BlockPos, Map<BlockPos, Link>> entry : links.entrySet()) {
            BlockPos from = entry.getKey();
            for (Link link : entry.getValue().values()) {
                double length = from.distSqr(link.to);
                if (changed.distSqr(from) <= length && changed.distSqr(link.to) <= length) {
                    result |= setClear(from, link, isClear.test(from, link.to));
                }
            }
        }
        return result;
    }

    private boolean setClear(@Nonnull BlockPos from, @Nonnull Link link, boolean clear) {
        LensEntry lens = lenses.get(from);
        boolean open = clear || lens != null && lens.ignoresBlocks();
        boolean changed = link.clear != clear || link.open != open;
        if (link.open != open) {
            chains.clear();
        }
        link.clear = clear;
        link.open = open;
        return changed;
    }

    /** The ways of the starlight from a source, which are kept until the network changes. */
    @Nonnull
    public StarlightChain getChain(@Nonnull BlockPos source) {
        StarlightChain chain = chains.get(source);
        if (chain == null) {
            chain = StarlightChain.build(this, source);
            chains.put(source.immutable(), chain);
        }
        return chain;
    }

    // ========================================================================
    // NBT
    // ========================================================================

    @Nonnull
    public CompoundTag saveToNBT(@Nonnull CompoundTag tag) {
        ListTag sourceList = new ListTag();
        sources.values().forEach(source -> sourceList.add(source.writeToNBT()));
        tag.put("sources", sourceList);

        ListTag lensList = new ListTag();
        lenses.forEach((pos, lens) -> {
            CompoundTag entry = new CompoundTag();
            entry.put("pos", NBTHelper.writeBlockPosToNBT(pos, new CompoundTag()));
            entry.putFloat("flowMultiplier", lens.flowMultiplier());
            entry.putBoolean("ignoresBlocks", lens.ignoresBlocks());
            lensList.add(entry);
        });
        tag.put("transmissions", lensList);

        ListTag linkList = new ListTag();
        links.forEach((from, outgoing) -> outgoing.values().forEach(link -> {
            CompoundTag entry = new TransmissionLink(from, link.to).writeToNBT();
            entry.putBoolean("blocked", !link.clear);
            linkList.add(entry);
        }));
        tag.put("links", linkList);
        return tag;
    }

    @Nonnull
    public static StarlightGraph loadFromNBT(@Nonnull CompoundTag tag) {
        StarlightGraph graph = new StarlightGraph();
        for (Tag entry : tag.getList("sources", Tag.TAG_COMPOUND)) {
            StarlightSource source = StarlightSource.readFromNBT((CompoundTag) entry);
            graph.sources.put(source.getPos(), source);
        }
        graph.updateProximity();

        ListTag lensList = tag.getList("transmissions", Tag.TAG_COMPOUND);
        for (int i = 0; i < lensList.size(); i++) {
            CompoundTag entry = lensList.getCompound(i);
            graph.lenses.put(NBTHelper.readBlockPosFromNBT(entry.getCompound("pos")),
                    new LensEntry(entry.getFloat("flowMultiplier"), entry.getBoolean("ignoresBlocks")));
        }

        ListTag linkList = tag.getList("links", Tag.TAG_COMPOUND);
        for (int i = 0; i < linkList.size(); i++) {
            CompoundTag entry = linkList.getCompound(i);
            TransmissionLink link = TransmissionLink.readFromNBT(entry);
            graph.addLink(link.getFrom(), link.getTo(), !entry.getBoolean("blocked"));
        }
        return graph;
    }
}
