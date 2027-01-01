package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.TransmutationHelper;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncStarlightNetwork;
import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.util.RaytraceAssist;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs the starlight network of one dimension: lets sources produce starlight, brings it to
 * the blocks at the end of their links and tells clients about the beams.
 */
public class WorldNetworkHandler extends SavedData {

    private static final String DATA_NAME = AstralSorcery.MODID + "_starlight_network";
    private static final int LIGHTNING_CHANCE = 40;

    @Nonnull
    private final ServerLevel level;
    @Nonnull
    private final StarlightGraph graph;
    /** Beams of each source that clients know about. */
    @Nonnull
    private final Map<BlockPos, Set<TransmissionLink>> syncedLinks = new HashMap<>();

    private WorldNetworkHandler(@Nonnull ServerLevel level, @Nonnull StarlightGraph graph) {
        this.level = level;
        this.graph = graph;
    }

    @Nonnull
    public static WorldNetworkHandler getOrCreate(@Nonnull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                tag -> new WorldNetworkHandler(level, StarlightGraph.loadFromNBT(tag)),
                () -> new WorldNetworkHandler(level, new StarlightGraph()),
                DATA_NAME);
    }

    @Nonnull
    public ServerLevel getLevel() {
        return level;
    }

    @Nonnull
    public StarlightGraph getGraph() {
        return graph;
    }

    // ========================================================================
    // Nodes and links
    // ========================================================================

    public void updateSource(@Nonnull BlockEntityCollectorCrystal crystal) {
        if (graph.addSource(crystal.getBlockPos()).update(crystal)) {
            setDirty();
        }
    }

    public void updateLens(@Nonnull BlockPos pos, @Nonnull StarlightGraph.LensEntry lens) {
        if (graph.setLens(pos, lens)) {
            setDirty();
        }
    }

    public void removeNode(@Nonnull BlockPos pos) {
        graph.removeNode(pos);
        setDirty();
    }

    /** Adds a link or, if there is one already, looks again whether anything blocks it. */
    public void addLink(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        graph.addLink(from, to, isClear(from, to));
        setDirty();
    }

    public void removeLink(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        if (graph.removeLink(from, to)) {
            setDirty();
        }
    }

    @Nonnull
    public List<BlockPos> getOutgoingTargets(@Nonnull BlockPos from) {
        return graph.getLinksFrom(from).stream().map(StarlightGraph.Link::getTo).toList();
    }

    /** Links that the starlight of a source flows along. */
    @Nonnull
    public Set<TransmissionLink> getActiveLinks(@Nonnull BlockPos source) {
        return graph.getChain(source).links();
    }

    private boolean isClear(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        if (!level.hasChunksAt(
                Math.min(from.getX(), to.getX()), Math.min(from.getZ(), to.getZ()),
                Math.max(from.getX(), to.getX()), Math.max(from.getZ(), to.getZ()))) {
            // Nothing can have changed there since the last look
            return graph.isClear(from, to);
        }
        return new RaytraceAssist(from, to).isClear(level);
    }

    /** Has to be called whenever a block is replaced by a different one. */
    public void onBlockChange(@Nonnull BlockPos pos) {
        if (graph.recheckLinksAround(pos, this::isClear)) {
            setDirty();
        }
    }

    /** Links the crystals of shrines and the like to a block below them. */
    public void attemptAutoLinkTo(@Nonnull BlockPos pos) {
        for (StarlightSource source : getAutoLinkSources(pos)) {
            if (source.getPos().getY() > pos.getY()) {
                addLink(source.getPos(), pos);
            }
        }
    }

    public void removeAutoLinkTo(@Nonnull BlockPos pos) {
        for (StarlightSource source : getAutoLinkSources(pos)) {
            removeLink(source.getPos(), pos);
        }
    }

    @Nonnull
    private List<StarlightSource> getAutoLinkSources(@Nonnull BlockPos pos) {
        double range = StarlightNetworkHelper.getMaxLinkRange();
        return graph.getSources().stream()
                .filter(source -> source.isAutoLink() && source.getPos().distSqr(pos) <= range * range)
                .toList();
    }

    // ========================================================================
    // Transmission
    // ========================================================================

    public void tick() {
        for (StarlightSource source : List.copyOf(graph.getSources())) {
            if (updateLoadedSource(source)) {
                transmit(source);
            }
        }
        syncChangedLinks();
    }

    /** @return false if the source doesn't exist any longer */
    private boolean updateLoadedSource(@Nonnull StarlightSource source) {
        if (!level.isLoaded(source.getPos())) return true;
        if (level.getBlockEntity(source.getPos()) instanceof BlockEntityCollectorCrystal crystal) {
            updateSource(crystal);
            return true;
        }
        removeNode(source.getPos());
        return false;
    }

    private void transmit(@Nonnull StarlightSource source) {
        StarlightChain chain = graph.getChain(source.getPos());
        // Only works while anything that the starlight passes is loaded
        if (chain.links().stream().noneMatch(link -> level.isLoaded(link.getTo()))) return;

        double starlight = source.produce(level);
        IWeakConstellation constellation = source.getConstellation();
        if (starlight <= 0 || constellation == null) return;

        BlockPos closest = source.getClosestSource();
        if (closest != null && level.random.nextInt(LIGHTNING_CHANCE) == 0) {
            PacketChannel.sendToAllTracking(new PktPlayEffect(PktPlayEffect.EffectType.LIGHTNING, source.getPos(),
                    constellation.getConstellationColor().darker().getRGB(), closest), level, source.getPos());
        }

        chain.endpoints().forEach((pos, share) -> {
            if (level.isLoaded(pos)) {
                deliver(pos, constellation, starlight * share);
            }
        });
        if (starlight > 0.01) {
            chain.lensEffects().forEach((pos, share) -> {
                if (share >= 0.01F && level.isLoaded(pos)
                        && level.getBlockEntity(pos) instanceof BlockEntityLens lens) {
                    lens.transmissionTick((float) (starlight * share));
                }
            });
        }
    }

    private void deliver(@Nonnull BlockPos pos, @Nonnull IWeakConstellation constellation, double amount) {
        if (level.getBlockEntity(pos) instanceof IStarlightReceiver receiver) {
            receiver.receiveStarlight(amount, constellation.getRegistryName());
        } else {
            TransmutationHelper.receiveStarlight(level, pos, amount);
        }
    }

    // ========================================================================
    // Client synchronization
    // ========================================================================

    private void syncChangedLinks() {
        for (BlockPos pos : new ArrayList<>(syncedLinks.keySet())) {
            if (graph.getSource(pos) == null) {
                syncedLinks.remove(pos);
                PacketChannel.sendToDimension(new PktSyncStarlightNetwork(pos, List.of()), level);
            }
        }
        for (StarlightSource source : graph.getSources()) {
            Set<TransmissionLink> links = getActiveLinks(source.getPos());
            if (!links.equals(syncedLinks.put(source.getPos(), links))) {
                PacketChannel.sendToDimension(
                        new PktSyncStarlightNetwork(source.getPos(), List.copyOf(links)), level);
            }
        }
    }

    public void syncAllToPlayer(@Nonnull ServerPlayer player) {
        for (StarlightSource source : graph.getSources()) {
            PacketChannel.sendToPlayer(new PktSyncStarlightNetwork(source.getPos(),
                    List.copyOf(getActiveLinks(source.getPos()))), player);
        }
    }

    @Override
    @Nonnull
    public CompoundTag save(@Nonnull CompoundTag tag) {
        return graph.saveToNBT(tag);
    }
}
