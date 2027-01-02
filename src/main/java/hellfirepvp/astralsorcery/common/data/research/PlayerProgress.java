package hellfirepvp.astralsorcery.common.data.research;

import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Player research and progression data. Stored as a Forge capability
 * on each Player entity via {@code PlayerCapabilityProvider}.
 *
 * <p>Tracks:
 * <ul>
 *   <li>Progression tier (discovery, attunement, constellation, etc.)</li>
 *   <li>Discovered constellations</li>
 *   <li>Attuned constellation (if player is attuned)</li>
 *   <li>Perk point allocation and configuration slots</li>
 * </ul>
 *
 * <p>1.16 -> 1.20 changes:
 * CompoundNBT -> CompoundTag, ListNBT -> ListTag,
 * StringNBT -> StringTag, INBT -> Tag</p>
 */
public class PlayerProgress {

    private static final String TAG_TIER = "tierReached";
    private static final String TAG_ATTUNED = "onceAttuned";
    private static final String TAG_CONSTELLATION = "attunedConstellation";
    private static final String TAG_DISCOVERED = "discoveredConstellations";
    private static final String TAG_SEEN = "seenConstellations";
    private static final String TAG_UNLOCKED_RESEARCH = "unlockedResearch";
    private static final String TAG_PERKS = "perkData";
    private static final String TAG_TOME = "tomeReceived";
    private static final String TAG_PAPERS = "storedConstellationPapers";
    private static final String TAG_PERK_ABILITIES = "usePerkAbilities";


    @Nonnull
    private ProgressionTier tierReached = ProgressionTier.DISCOVERY;
    private boolean onceAttuned = false;
    private boolean tomeReceived = false;
    @Nullable
    private ResourceLocation attunedConstellation = null;
    @Nonnull
    private final Set<ResourceLocation> discoveredConstellations = new HashSet<>();
    /** Constellations known from a paper, in the order they were seen. Contains all discovered ones. */
    private final Set<ResourceLocation> seenConstellations = new LinkedHashSet<>();
    /** Constellations of the papers that the player keeps in their tome. */
    private final List<ResourceLocation> storedConstellationPapers = new ArrayList<>();

    // Perk system fields
    @Nonnull
    private final PlayerPerkData perkData = new PlayerPerkData();
    private boolean usePerkAbilities = true;
    @Nonnull
    private final Set<ResourceLocation> unlockedResearch = new HashSet<>();

    // Shifting Stone configuration slots
    private boolean valid = true;

    /**
     * Stands in for the progress of players that have none (anymore). Changes to it are lost.
     */
    @Nonnull
    public static PlayerProgress createInvalid() {
        PlayerProgress progress = new PlayerProgress();
        progress.valid = false;
        return progress;
    }

    public boolean isValid() {
        return valid;
    }

    // ---- Progression tier ----

    @Nonnull
    public ProgressionTier getTierReached() {
        return tierReached;
    }

    public void setTierReached(@Nonnull ProgressionTier tier) {
        this.tierReached = tier;
    }

    public boolean isAtLeast(@Nonnull ProgressionTier tier) {
        return tierReached.isThisLaterOrEqual(tier);
    }

    // ---- Attunement ----

    public boolean wasOnceAttuned() {
        return onceAttuned;
    }

    public void setOnceAttuned(boolean attuned) {
        this.onceAttuned = attuned;
    }

    @Nullable
    public ResourceLocation getAttunedConstellation() {
        return attunedConstellation;
    }

    public void setAttunedConstellation(@Nullable ResourceLocation constellation) {
        this.attunedConstellation = constellation;
        if (constellation != null) {
            this.onceAttuned = true;
        }
    }

    // ---- Constellation discovery ----

    @Nonnull
    public Set<ResourceLocation> getDiscoveredConstellations() {
        return Collections.unmodifiableSet(discoveredConstellations);
    }

    public boolean isAttuned() {
        return attunedConstellation != null;
    }

    public boolean hasConstellationDiscovered(@Nonnull IConstellation constellation) {
        return hasDiscovered(constellation.getRegistryName());
    }

    public boolean hasDiscovered(@Nonnull ResourceLocation constellation) {
        return discoveredConstellations.contains(constellation);
    }

    public boolean discoverConstellation(@Nonnull ResourceLocation constellation) {
        seenConstellations.add(constellation);
        return discoveredConstellations.add(constellation);
    }

    public boolean undiscoverConstellation(@Nonnull ResourceLocation constellation) {
        return discoveredConstellations.remove(constellation);
    }

    @Nonnull
    public Set<ResourceLocation> getSeenConstellations() {
        return Collections.unmodifiableSet(seenConstellations);
    }

    /**
     * Whether the player has seen a drawing of the constellation. Only then it can be recognised, and
     * discovered, in the sky.
     */
    public boolean hasSeen(@Nonnull ResourceLocation constellation) {
        return seenConstellations.contains(constellation);
    }

    /** @return true if the constellation was new to the player */
    public boolean memorizeConstellation(@Nonnull ResourceLocation constellation) {
        return seenConstellations.add(constellation);
    }

    @Nonnull
    public List<ResourceLocation> getStoredConstellationPapers() {
        return Collections.unmodifiableList(storedConstellationPapers);
    }

    public void setStoredConstellationPapers(@Nonnull Collection<ResourceLocation> constellations) {
        storedConstellationPapers.clear();
        storedConstellationPapers.addAll(constellations);
    }

    /** Whether the player got the tome that everyone starts with. */
    public boolean didReceiveTome() {
        return tomeReceived;
    }

    public void setTomeReceived(boolean received) {
        this.tomeReceived = received;
    }

    // ---- Perks ----

    @Nonnull
    public PlayerPerkData getPerkData() {
        return perkData;
    }

    /** Whether the special abilities of the infused crystal tools are switched on. */
    public boolean doPerkAbilities() {
        return usePerkAbilities;
    }

    public void setUsePerkAbilities(boolean usePerkAbilities) {
        this.usePerkAbilities = usePerkAbilities;
    }

    // ---- Research / Knowledge ----

    @Nonnull
    public Set<ResourceLocation> getUnlockedResearch() {
        return Collections.unmodifiableSet(unlockedResearch);
    }

    public boolean hasResearch(@Nonnull ResourceLocation key) {
        return unlockedResearch.contains(key);
    }

    public boolean hasResearch(@Nonnull ResearchProgression progression) {
        return unlockedResearch.contains(progression.getRegistryKey());
    }

    @Nonnull
    public Set<ResearchProgression> getResearchProgression() {
        Set<ResearchProgression> result = new HashSet<>();
        for (ResearchProgression prog : ResearchProgression.values()) {
            if (prog != null && hasResearch(prog)) {
                result.add(prog);
            }
        }
        return result;
    }

    public void unlockResearch(@Nonnull ResourceLocation key) {
        unlockedResearch.add(key);
    }

    public void forceGainResearch(@Nonnull ResearchProgression progression) {
        unlockedResearch.add(progression.getRegistryKey());
    }

    public void setUnlockedResearch(@Nonnull Collection<ResourceLocation> keys) {
        unlockedResearch.clear();
        unlockedResearch.addAll(keys);
    }

    // ---- NBT serialization ----

    @Nonnull
    public CompoundTag writeToNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_TIER, tierReached.ordinal());
        tag.putBoolean(TAG_ATTUNED, onceAttuned);
        tag.putBoolean(TAG_TOME, tomeReceived);
        if (attunedConstellation != null) {
            tag.putString(TAG_CONSTELLATION, attunedConstellation.toString());
        }
        ListTag discovered = new ListTag();
        for (ResourceLocation rl : discoveredConstellations) {
            discovered.add(StringTag.valueOf(rl.toString()));
        }
        tag.put(TAG_DISCOVERED, discovered);

        ListTag seen = new ListTag();
        for (ResourceLocation rl : seenConstellations) {
            seen.add(StringTag.valueOf(rl.toString()));
        }
        tag.put(TAG_SEEN, seen);

        ListTag papers = new ListTag();
        for (ResourceLocation rl : storedConstellationPapers) {
            papers.add(StringTag.valueOf(rl.toString()));
        }
        tag.put(TAG_PAPERS, papers);
        CompoundTag perks = new CompoundTag();
        perkData.save(perks);
        tag.put(TAG_PERKS, perks);
        tag.putBoolean(TAG_PERK_ABILITIES, usePerkAbilities);
        ListTag researchList = new ListTag();
        for (ResourceLocation rl : unlockedResearch) {
            researchList.add(StringTag.valueOf(rl.toString()));
        }
        tag.put(TAG_UNLOCKED_RESEARCH, researchList);
        return tag;
    }

    public void readFromNBT(@Nonnull CompoundTag tag) {
        readFromNBT(tag, LogicalSide.SERVER);
    }

    /**
     * @param side {@link LogicalSide#CLIENT} for data that the server sent
     */
    public void readFromNBT(@Nonnull CompoundTag tag, @Nonnull LogicalSide side) {
        int tierOrd = tag.getInt(TAG_TIER);
        ProgressionTier[] tiers = ProgressionTier.values();
        this.tierReached = (tierOrd >= 0 && tierOrd < tiers.length)
                ? tiers[tierOrd] : ProgressionTier.DISCOVERY;
        this.onceAttuned = tag.getBoolean(TAG_ATTUNED);
        this.tomeReceived = tag.getBoolean(TAG_TOME);
        this.attunedConstellation = tag.contains(TAG_CONSTELLATION)
                ? ResourceLocation.tryParse(tag.getString(TAG_CONSTELLATION))
                : null;
        this.discoveredConstellations.clear();
        if (tag.contains(TAG_DISCOVERED)) {
            ListTag list = tag.getList(TAG_DISCOVERED, Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation rl = ResourceLocation.tryParse(list.getString(i));
                if (rl != null) discoveredConstellations.add(rl);
            }
        }

        this.seenConstellations.clear();
        ListTag seenList = tag.getList(TAG_SEEN, Tag.TAG_STRING);
        for (int i = 0; i < seenList.size(); i++) {
            ResourceLocation rl = ResourceLocation.tryParse(seenList.getString(i));
            if (rl != null) seenConstellations.add(rl);
        }
        this.seenConstellations.addAll(this.discoveredConstellations);

        this.storedConstellationPapers.clear();
        ListTag papers = tag.getList(TAG_PAPERS, Tag.TAG_STRING);
        for (int i = 0; i < papers.size(); i++) {
            ResourceLocation rl = ResourceLocation.tryParse(papers.getString(i));
            if (rl != null) storedConstellationPapers.add(rl);
        }
        this.perkData.load(this, tag.getCompound(TAG_PERKS), side);
        this.usePerkAbilities = !tag.contains(TAG_PERK_ABILITIES) || tag.getBoolean(TAG_PERK_ABILITIES);
        this.unlockedResearch.clear();
        if (tag.contains(TAG_UNLOCKED_RESEARCH)) {
            ListTag researchList = tag.getList(TAG_UNLOCKED_RESEARCH, Tag.TAG_STRING);
            for (int i = 0; i < researchList.size(); i++) {
                ResourceLocation rl = ResourceLocation.tryParse(researchList.getString(i));
                if (rl != null) unlockedResearch.add(rl);
            }
        }
    }

    /** What can be passed on with a scroll: everything but the attunement, the perks and the stored papers. */
    @Nonnull
    public CompoundTag writeKnowledge() {
        CompoundTag tag = writeToNBT();
        tag.remove(TAG_CONSTELLATION);
        tag.remove(TAG_PERKS);
        tag.remove(TAG_PAPERS);
        tag.remove(TAG_TOME);
        tag.remove(TAG_PERK_ABILITIES);
        return tag;
    }

    /** Adds what another player knows. */
    public void acceptMergeFrom(@Nonnull PlayerProgress other) {
        other.seenConstellations.forEach(this::memorizeConstellation);
        other.discoveredConstellations.forEach(this::discoverConstellation);
        if (other.tierReached.isThisLaterOrEqual(this.tierReached)) {
            this.tierReached = other.tierReached;
        }
        this.unlockedResearch.addAll(other.unlockedResearch);
    }

    /**
     * Copy all data from another PlayerProgress instance.
     * Used for syncing or cloning on death/respawn.
     */
    public void copyFrom(@Nonnull PlayerProgress other) {
        this.tierReached = other.tierReached;
        this.onceAttuned = other.onceAttuned;
        this.tomeReceived = other.tomeReceived;
        this.attunedConstellation = other.attunedConstellation;
        this.discoveredConstellations.clear();
        this.discoveredConstellations.addAll(other.discoveredConstellations);
        this.seenConstellations.clear();
        this.seenConstellations.addAll(other.seenConstellations);
        setStoredConstellationPapers(List.copyOf(other.storedConstellationPapers));
        this.perkData.copyFrom(other.perkData);
        this.usePerkAbilities = other.usePerkAbilities;
        setUnlockedResearch(List.copyOf(other.unlockedResearch));
    }
}
