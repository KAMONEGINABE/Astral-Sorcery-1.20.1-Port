package hellfirepvp.astralsorcery.common.data.research;

import hellfirepvp.astralsorcery.common.advancement.AstralAdvancementTriggers;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncModifierSource;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncPerkActivity;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Static utility for mutating and syncing player progression state.
 * All methods are server-side only.
 *
 * <p>1.16 → 1.20: ResearchHelper/ResearchSyncHelper collapsed into
 * PlayerProgressManager; ResearchProgression enum dropped (progress is now
 * tracked as unlocked ResourceLocation keys via PlayerProgress); tier-only
 * grants are sufficient for the gated content in the port.</p>
 */
public final class ResearchManager {

    private ResearchManager() {}

    /**
     * Advances the player's tier if {@code tier} is higher than their current tier.
     * Also grants any {@link ResearchProgression} entries that become eligible at the new tier.
     * Does NOT sync — callers must call {@link PlayerProgressManager#syncProgress} when done.
     *
     * @return true if the tier was actually advanced
     */
    public static boolean grantTier(@Nonnull ServerPlayer player, @Nonnull ProgressionTier tier) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return false;
        boolean advanced = !progress.isAtLeast(tier);
        if (advanced) {
            progress.setTierReached(tier);
            player.sendSystemMessage(Component.translatable("astralsorcery.progress.gain.progress.chat")
                    .withStyle(ChatFormatting.BLUE));
        }
        for (ResearchProgression gained : grantEligibleProgressions(progress)) {
            player.sendSystemMessage(Component.translatable("astralsorcery.progress.gain.research.chat", gained.getName())
                    .withStyle(ChatFormatting.AQUA));
        }
        return advanced;
    }

    /**
     * Grants all {@link ResearchProgression} entries the player is now eligible for
     * based on their current tier and already-unlocked progressions.
     * Called automatically by {@link #grantTier} and on player login.
     *
     * @return the ones that are new
     */
    public static List<ResearchProgression> grantEligibleProgressions(@Nonnull PlayerProgress progress) {
        List<ResearchProgression> gained = new ArrayList<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ResearchProgression prog : ResearchProgression.values()) {
                if (progress.hasResearch(prog)) continue;
                if (!progress.isAtLeast(prog.getRequiredProgress())) continue;
                boolean preMet = prog.getPreConditions().stream()
                        .allMatch(progress::hasResearch);
                if (preMet) {
                    progress.forceGainResearch(prog);
                    gained.add(prog);
                    changed = true;
                }
            }
        }
        return gained;
    }

    /**
     * Called on player login to ensure they have DISCOVERY research and any
     * progressions they have already earned through their tier. Gives them a tome the first time.
     */
    public static void onPlayerLogin(@Nonnull ServerPlayer player) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return;
        // Always grant DISCOVERY — every player starts here
        progress.forceGainResearch(ResearchProgression.DISCOVERY);
        grantEligibleProgressions(progress);
        if (CommonConfig.CONFIG.giveJournalOnJoin.get() && !progress.didReceiveTome()
                && player.getInventory().add(new ItemStack(ItemsAS.TOME.get()))) {
            progress.setTomeReceived(true);
        }
        sync(player);
    }

    /**
     * Marks a constellation as discovered for the player and syncs to the client.
     *
     * @return true if it was newly discovered (not already in the set)
     */
    public static boolean discoverConstellation(@Nonnull ServerPlayer player,
                                                @Nonnull ResourceLocation constellationKey) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return false;
        boolean added = progress.discoverConstellation(constellationKey);
        if (added) {
            IConstellation cst = ConstellationRegistry.getConstellation(constellationKey);
            if (cst != null) {
                AstralAdvancementTriggers.DISCOVER_CONSTELLATION.trigger(player, cst);
            }
            sync(player);
        }
        return added;
    }

    /**
     * Attunes a player to a constellation, or to none. The perks they had are gone, as is their perk
     * experience; they get the perk in the middle of the constellation's part of the tree.
     */
    public static boolean setAttunedConstellation(@Nonnull ServerPlayer player,
                                                  @Nullable IMajorConstellation constellation) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid() || constellation != null && !progress.hasDiscovered(constellation.getRegistryName())) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        removeAllAllocatedPerks(progress, player);
        perkData.setExp(0);
        progress.setAttunedConstellation(constellation == null ? null : constellation.getRegistryName());
        RootPerk root = PerkTree.PERK_TREE.getRootPerk(LogicalSide.SERVER, progress.getAttunedConstellation());
        if (root != null) {
            doApplyPerk(progress, perkData, player, root, PlayerPerkAllocation.unlock());
        }
        if (constellation != null) {
            AstralAdvancementTriggers.ATTUNE_SELF.trigger(player, constellation);
        }
        sync(player);
        return true;
    }

    /**
     * What the attunement altar does to a player.
     */
    public static void attuneTo(@Nonnull ServerPlayer player, @Nonnull ResourceLocation constellationKey) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return;
        progress.discoverConstellation(constellationKey);
        grantTier(player, ProgressionTier.ATTUNEMENT);
        if (ConstellationRegistry.getConstellation(constellationKey) instanceof IMajorConstellation major) {
            setAttunedConstellation(player, major);
        }
        sync(player);
    }

    /** Called when the infuser finishes a recipe that the player started. */
    public static void informCraftedInfuser(@Nonnull ServerPlayer player) {
        grantTier(player, ProgressionTier.BASIC_CRAFT);
        sync(player);
    }

    /**
     * Called when an altar upgrade recipe completes. Grants the progression tier
     * matching the new altar tier (and all lower tiers via fallthrough) in one sync.
     *
     * @param player    the nearest server player (may be null — no-op if so)
     * @param altarType the tier that was just unlocked
     */
    public static void informCraftedAltar(@Nullable ServerPlayer player,
                                          @Nonnull BlockAltar.AltarType altarType) {
        if (player == null) return;
        switch (altarType) {
            case RADIANCE -> {
                grantTier(player, ProgressionTier.TRAIT_CRAFT);
                grantTier(player, ProgressionTier.CONSTELLATION_CRAFT);
                grantTier(player, ProgressionTier.ATTUNEMENT);
                grantTier(player, ProgressionTier.BASIC_CRAFT);
            }
            case CONSTELLATION -> {
                grantTier(player, ProgressionTier.CONSTELLATION_CRAFT);
                grantTier(player, ProgressionTier.ATTUNEMENT);
                grantTier(player, ProgressionTier.BASIC_CRAFT);
            }
            case ATTUNEMENT -> {
                grantTier(player, ProgressionTier.ATTUNEMENT);
                grantTier(player, ProgressionTier.BASIC_CRAFT);
            }
            default -> grantTier(player, ProgressionTier.BASIC_CRAFT);
        }
        sync(player);
    }

    /**
     * The player saw a drawing of the constellation, which lets them find it in the sky.
     * Doesn't discover it.
     *
     * @return true if the constellation was new to the player
     */
    public static boolean memorizeConstellation(@Nonnull ServerPlayer player,
                                                @Nonnull ResourceLocation constellationKey) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null || !progress.memorizeConstellation(constellationKey)) return false;
        sync(player);
        return true;
    }

    /** Saves the papers that the player keeps in their tome. */
    public static void updateConstellationPapers(@Nonnull ServerPlayer player,
                                                 @Nonnull List<ResourceLocation> constellations) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return;
        progress.setStoredConstellationPapers(constellations);
        sync(player);
    }

    public static boolean setPerkData(ServerPlayer player, @Nonnull AbstractPerk perk, CompoundTag previousData, CompoundTag newData) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.hasPerkAllocation(perk)) {
            return false;
        }
        PerkEffectHelper.modifySource(player, LogicalSide.SERVER, perk, PerkEffectHelper.Action.REMOVE);
        progress.getPerkData().updatePerkData(perk, newData);
        PerkEffectHelper.modifySource(player, LogicalSide.SERVER, perk, PerkEffectHelper.Action.ADD);
        PacketChannel.sendToPlayer(PktSyncPerkActivity.changeData(perk.getRegistryName(), previousData, newData), player);
        sync(player);
        return true;
    }

    public static boolean applyPerk(ServerPlayer player, @Nonnull AbstractPerk perk, PlayerPerkAllocation allocation) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (allocation.getType() == PerkAllocationType.UNLOCKED && !perkData.hasFreeAllocationPoint(player, LogicalSide.SERVER)) {
            return false;
        }
        if (!doApplyPerk(progress, perkData, player, perk, allocation)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean applyPerkSeal(ServerPlayer player, @Nonnull AbstractPerk perk) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.hasPerkAllocation(perk)) {
            return false;
        }
        if (perkData.isPerkSealed(perk)) {
            return false;
        }
        if (!perkData.canSealPerk(perk)) {
            return false;
        }
        PerkEffectHelper.modifySource(player, LogicalSide.SERVER, perk, PerkEffectHelper.Action.REMOVE);
        PacketChannel.sendToPlayer(PktSyncModifierSource.remove(perk), player);
        if (!perkData.sealPerk(perk)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean breakPerkSeal(ServerPlayer player, @Nonnull AbstractPerk perk) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.isPerkSealed(perk)) {
            return false;
        }
        if (!perkData.breakSeal(perk)) {
            return false;
        }
        PerkEffectHelper.modifySource(player, LogicalSide.SERVER, perk, PerkEffectHelper.Action.ADD);
        sync(player);
        PacketChannel.sendToPlayer(PktSyncModifierSource.add(perk), player);
        return true;
    }

    public static boolean grantFreePerkPoint(ServerPlayer player, ResourceLocation token) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        if (!progress.getPerkData().grantFreeAllocationPoint(token)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean revokeFreePoint(ServerPlayer player, ResourceLocation token) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        if (!progress.getPerkData().tryRevokeAllocationPoint(token)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean forceApplyPerk(ServerPlayer player, @Nonnull AbstractPerk perk, PlayerPerkAllocation allocation) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (!doApplyPerk(progress, perkData, player, perk, allocation)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean removePerk(ServerPlayer player, AbstractPerk perk, PlayerPerkAllocation allocation) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.hasPerkAllocation(perk, allocation.getType())) {
            return false;
        }
        if (!doRemovePerk(progress, player, LogicalSide.SERVER, perk, allocation, true)) {
            return false;
        }
        sync(player);
        return true;
    }

    public static boolean resetPerks(ServerPlayer player) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        removeAllAllocatedPerks(progress, player);
        sync(player);
        return true;
    }

    private static void removeAllAllocatedPerks(PlayerProgress progress, ServerPlayer player) {
        PlayerPerkData perkData = progress.getPerkData();
        ArrayList<AbstractPerk> allocatedPerks = new ArrayList<AbstractPerk>(perkData.getAllocatedPerks(PerkAllocationType.UNLOCKED));
        ArrayList<AbstractPerk> syncRemovable = new ArrayList<AbstractPerk>();
        for (AbstractPerk perk : allocatedPerks) {
            if (!doRemovePerk(progress, player, LogicalSide.SERVER, perk, PlayerPerkAllocation.unlock(), false)) continue;
            syncRemovable.add(perk);
        }
        List<ResourceLocation> removals = syncRemovable.stream().map(AbstractPerk::getRegistryName).collect(Collectors.toList());
        PacketChannel.sendToPlayer(PktSyncPerkActivity.remove(removals), player);
    }

    private static boolean doRemovePerk(PlayerProgress progress, ServerPlayer player, LogicalSide side, AbstractPerk perk, PlayerPerkAllocation allocation, boolean sync) {
        CompoundTag data;
        PlayerPerkData perkData = progress.getPerkData();
        if (perkData.hasPerkAllocation(perk, allocation.getType()) && (data = perkData.getData(perk)) != null) {
            PerkRemovalResult actualResult;
            PerkRemovalResult removeResult = perkData.removePerkAllocation(perk, allocation, true);
            if (removeResult.isFailure()) {
                return false;
            }
            if (removeResult.removesPerk()) {
                PerkEffectHelper.modifySource(player, side, perk, PerkEffectHelper.Action.REMOVE);
            }
            if (removeResult.removesAllocationType()) {
                perk.onRemovePerkServer(player, allocation.getType(), progress, data);
            }
            if ((actualResult = perkData.removePerkAllocation(perk, allocation, false)).removesPerk() && sync) {
                PacketChannel.sendToPlayer(PktSyncModifierSource.remove(perk), player);
            }
            return true;
        }
        return false;
    }

    private static boolean doApplyPerk(PlayerProgress progress, PlayerPerkData perkData, ServerPlayer player, AbstractPerk perk, PlayerPerkAllocation allocation) {
        if (!perkData.applyPerkAllocation(perk, allocation, true)) {
            return false;
        }
        if (perkData.hasPerkAllocation(perk)) {
            if (!perkData.hasPerkAllocation(perk, allocation.getType())) {
                CompoundTag data = perkData.getData(perk);
                perk.onUnlockPerkServer(player, allocation.getType(), progress, data);
            }
            return perkData.applyPerkAllocation(perk, allocation, false);
        }
        CompoundTag data = new CompoundTag();
        perk.onUnlockPerkServer(player, allocation.getType(), progress, data);
        perkData.applyPerkAllocation(perk, allocation, false);
        perkData.updatePerkData(perk, data);
        PerkEffectHelper.modifySource(player, LogicalSide.SERVER, perk, PerkEffectHelper.Action.ADD);
        PacketChannel.sendToPlayer(PktSyncModifierSource.add(perk), player);
        return true;
    }

    public static boolean togglePerkAbilities(ServerPlayer player) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        progress.setUsePerkAbilities(!progress.doPerkAbilities());
        sync(player);
        return true;
    }

    public static boolean setExp(ServerPlayer player, long exp) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        progress.getPerkData().setExp(exp);
        AstralAdvancementTriggers.PERK_LEVEL.trigger(player);
        sync(player);
        return true;
    }

    public static boolean modifyExp(ServerPlayer player, double exp) {
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        if (!progress.isValid()) {
            return false;
        }
        progress.getPerkData().modifyExp(exp, player);
        AstralAdvancementTriggers.PERK_LEVEL.trigger(player);
        sync(player);
        return true;
    }

    public static void wipeProgress(@Nonnull ServerPlayer player) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return;
        resetPerks(player);
        progress.copyFrom(new PlayerProgress());
        progress.forceGainResearch(ResearchProgression.DISCOVERY);
        sync(player);
    }

    /** Adds knowledge of another player. */
    public static boolean mergeProgress(@Nonnull PlayerProgress toMergeFrom, @Nonnull ServerPlayer player) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null || !progress.isValid()) return false;
        progress.acceptMergeFrom(toMergeFrom);
        sync(player);
        return true;
    }

    public static boolean forceMaximizeAll(@Nonnull ServerPlayer player) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null) return false;
        progress.setTierReached(ProgressionTier.TRAIT_CRAFT);
        for (IConstellation cst : ConstellationRegistry.getAllConstellations()) {
            progress.discoverConstellation(cst.getRegistryName());
        }
        grantEligibleProgressions(progress);
        progress.setOnceAttuned(true);
        sync(player);
        return true;
    }

    private static void sync(@Nonnull ServerPlayer player) {
        PlayerProgressManager.syncProgress(player);
    }
}
