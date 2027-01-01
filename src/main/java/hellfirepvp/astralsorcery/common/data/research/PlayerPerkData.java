package hellfirepvp.astralsorcery.common.data.research;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkLevelManager;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.util.MapStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class PlayerPerkData {
    private Set<ResourceLocation> freePointTokens = new HashSet<ResourceLocation>();
    private Map<AbstractPerk, AppliedPerk> perks = new HashMap<AbstractPerk, AppliedPerk>();
    private double perkExp = 0.0;

    public Collection<AbstractPerk> getSealedPerks() {
        return this.perks.values().stream().filter(AppliedPerk::isSealed).map(AppliedPerk::getPerk).collect(Collectors.toList());
    }

    public Collection<AbstractPerk> getEffectGrantingPerks() {
        return this.perks.values().stream().filter(appliedPerk -> !appliedPerk.isSealed()).map(AppliedPerk::getPerk).collect(Collectors.toList());
    }

    public Collection<AbstractPerk> getAllocatedPerks(PerkAllocationType type) {
        return this.perks.values().stream().filter(appliedPerk -> appliedPerk.isAllocated(type)).map(AppliedPerk::getPerk).collect(Collectors.toList());
    }

    public Collection<PerkAllocationType> getAllocationTypes(AbstractPerk perk) {
        return findAppliedPerk(perk).map(AppliedPerk::getApplicationTypes).orElse(Collections.emptySet());
    }

    public boolean hasPerkEffect(Predicate<AbstractPerk> perkMatch) {
        return hasPerkAllocation(perkMatch) && !isPerkSealed(perkMatch);
    }

    public boolean hasPerkEffect(AbstractPerk perk) {
        return hasPerkAllocation(perk) && !isPerkSealed(perk);
    }

    public boolean hasPerkAllocation(Predicate<AbstractPerk> perkMatch) {
        return findAppliedPerk(perkMatch).isPresent();
    }

    public boolean hasPerkAllocation(AbstractPerk perk) {
        return findAppliedPerk(perk).isPresent();
    }

    public boolean hasPerkAllocation(AbstractPerk perk, PerkAllocationType type) {
        return findAppliedPerk(perk).map(appliedPerk -> appliedPerk.isAllocated(type)).orElse(false);
    }

    protected boolean canSealPerk(AbstractPerk perk) {
        return !isPerkSealed(perk) && hasPerkAllocation(perk);
    }

    public boolean isPerkSealed(AbstractPerk perk) {
        return findAppliedPerk(perk).map(AppliedPerk::isSealed).orElse(false);
    }

    public boolean isPerkSealed(Predicate<AbstractPerk> perkMatch) {
        return findAppliedPerk(perkMatch).map(AppliedPerk::isSealed).orElse(false);
    }

    protected boolean sealPerk(AbstractPerk perk) {
        if (!canSealPerk(perk)) {
            return false;
        }
        return findAppliedPerk(perk).map(appliedPerk -> appliedPerk.setSealed(true)).orElse(false);
    }

    protected boolean breakSeal(AbstractPerk perk) {
        return findAppliedPerk(perk).filter(AppliedPerk::isSealed).map(appliedPerk -> appliedPerk.setSealed(false)).orElse(false);
    }

    public boolean updatePerkData(AbstractPerk perk, CompoundTag data) {
        AppliedPerk appliedPerk = this.perks.get(perk);
        if (appliedPerk == null) {
            return false;
        }
        appliedPerk.perkData = data.copy();
        return true;
    }

    public boolean applyPerkAllocation(AbstractPerk perk, PlayerPerkAllocation allocation, boolean simulate) {
        if (simulate && !this.perks.containsKey(perk)) {
            return true;
        }
        AppliedPerk appliedPerk = this.perks.computeIfAbsent(perk, AppliedPerk::new);
        return appliedPerk.addAllocation(allocation, simulate);
    }

    public PerkRemovalResult removePerkAllocation(AbstractPerk perk, PlayerPerkAllocation allocation, boolean simulate) {
        AppliedPerk appliedPerk = this.perks.get(perk);
        if (appliedPerk == null) {
            return PerkRemovalResult.FAILURE;
        }
        if (appliedPerk.isAllocated(allocation.getType())) {
            PerkRemovalResult result = appliedPerk.removeAllocation(allocation, simulate);
            if (result.isFailure()) {
                return result;
            }
            if (!simulate && result == PerkRemovalResult.REMOVE_PERK) {
                this.perks.remove(perk);
            }
            return result;
        }
        return PerkRemovalResult.FAILURE;
    }

    @Nullable
    public CompoundTag getData(AbstractPerk perk) {
        return findAppliedPerk(perk).map(AppliedPerk::getPerkData).map(CompoundTag::copy).orElse(null);
    }

    @Nullable
    public CompoundTag getMetaData(AbstractPerk perk) {
        return findAppliedPerk(perk).map(AppliedPerk::getApplicationData).orElse(null);
    }

    private Optional<AppliedPerk> findAppliedPerk(AbstractPerk perk) {
        return Optional.ofNullable(this.perks.get(perk));
    }

    private Optional<AppliedPerk> findAppliedPerk(Predicate<AbstractPerk> perkFilter) {
        return MapStream.of(this.perks).filterKey(perkFilter).valueStream().findFirst();
    }

    protected boolean grantFreeAllocationPoint(ResourceLocation freePointToken) {
        if (this.freePointTokens.contains(freePointToken)) {
            return false;
        }
        this.freePointTokens.add(freePointToken);
        return true;
    }

    protected boolean tryRevokeAllocationPoint(ResourceLocation token) {
        return this.freePointTokens.remove(token);
    }

    public Collection<ResourceLocation> getFreePointTokens() {
        return Collections.unmodifiableCollection(this.freePointTokens);
    }

    public int getAvailablePerkPoints(Player player, LogicalSide side) {
        int allocatedPerks = (int)this.perks.values().stream().filter(perk -> perk.isAllocated(PerkAllocationType.UNLOCKED)).count() - 1;
        int allocationLevels = PerkLevelManager.getLevel(getPerkExp(), player, side);
        return allocationLevels + this.freePointTokens.size() - allocatedPerks;
    }

    public boolean hasFreeAllocationPoint(Player player, LogicalSide side) {
        return getAvailablePerkPoints(player, side) > 0;
    }

    public double getPerkExp() {
        return this.perkExp;
    }

    public int getPerkLevel(Player player, LogicalSide side) {
        return PerkLevelManager.getLevel(getPerkExp(), player, side);
    }

    public float getPercentToNextLevel(Player player, LogicalSide side) {
        return PerkLevelManager.getNextLevelPercent(getPerkExp(), player, side);
    }

    protected void modifyExp(double exp, Player player) {
        int currLevel = PerkLevelManager.getLevel(getPerkExp(), player, LogicalSide.SERVER);
        if (exp >= 0.0 && currLevel >= PerkLevelManager.getLevelCap(LogicalSide.SERVER, player)) {
            return;
        }
        long expThisLevel = PerkLevelManager.getExpForLevel(currLevel, player, LogicalSide.SERVER);
        long expNextLevel = PerkLevelManager.getExpForLevel(currLevel + 1, player, LogicalSide.SERVER);
        long cap = Mth.lfloor((double)((float)(expNextLevel - expThisLevel) * 0.08f));
        if (exp > (double)cap) {
            exp = cap;
        }
        this.perkExp = Math.max(this.perkExp + exp, 0.0);
    }

    protected void setExp(double exp) {
        this.perkExp = Math.max(exp, 0.0);
    }

    void clear() {
        this.perkExp = 0;
        this.freePointTokens.clear();
        this.perks.clear();
    }

    void copyFrom(PlayerPerkData other) {
        this.perkExp = other.perkExp;
        this.freePointTokens = new HashSet<>(other.freePointTokens);
        this.perks = new HashMap<>(other.perks);
    }

    /**
     * @param side the side whose perk tree the saved perks are looked up in. What the server sends to a
     *             client always belongs to the tree the client got from it.
     */
    void load(PlayerProgress progress, CompoundTag tag, LogicalSide side) {
        this.perks.clear();
        this.freePointTokens.clear();
        this.perkExp = tag.getDouble("perkExp");
        long treeVersion = tag.getLong("perkTreeVersion");
        if (side.isServer() && PerkTree.PERK_TREE.getVersion(side).map(v -> v != treeVersion).orElse(true)) {
            resetToRoot(progress);
            return;
        }
        for (Tag token : tag.getList("tokens", Tag.TAG_STRING)) {
            ResourceLocation key = ResourceLocation.tryParse(token.getAsString());
            if (key != null) {
                this.freePointTokens.add(key);
            }
        }
        for (Tag perk : tag.getList("perks", Tag.TAG_COMPOUND)) {
            AppliedPerk.deserialize((CompoundTag) perk, side).ifPresent(p -> this.perks.put(p.getPerk(), p));
        }
    }

    /** The perk tree changed since this was saved: start over, but keep the level. */
    private void resetToRoot(PlayerProgress progress) {
        RootPerk root = PerkTree.PERK_TREE.getRootPerk(LogicalSide.SERVER, progress.getAttunedConstellation());
        if (root != null) {
            AstralSorcery.log.info("Clearing the perks of a player because the perk tree changed");
            AppliedPerk newPerk = new AppliedPerk(root);
            newPerk.addAllocation(PlayerPerkAllocation.unlock(), false);
            root.onUnlockPerkServer(null, PerkAllocationType.UNLOCKED, progress, newPerk.getPerkData());
            this.perks.put(root, newPerk);
        }
    }

    void save(CompoundTag tag) {
        PerkTree.PERK_TREE.getVersion(LogicalSide.SERVER).ifPresent(version -> tag.putLong("perkTreeVersion", version.longValue()));
        tag.putDouble("perkExp", this.perkExp);
        ListTag tokens = new ListTag();
        for (ResourceLocation key : this.freePointTokens) {
            tokens.add(StringTag.valueOf((String)key.toString()));
        }
        tag.put("tokens", (Tag)tokens);
        ListTag perks = new ListTag();
        for (AppliedPerk perk : this.perks.values()) {
            perks.add(perk.serialize());
        }
        tag.put("perks", (Tag)perks);
    }

    public static class AppliedPerk {
        private static final String SEALED_KEY = "sealed";
        private static final String APPLICATION_KEYS = "application";
        private final AbstractPerk perk;
        private CompoundTag perkData = new CompoundTag();
        private CompoundTag applicationData = new CompoundTag();
        private Set<PerkAllocationType> applicationTypes = new HashSet<PerkAllocationType>();

        public AppliedPerk(AbstractPerk perk) {
            this.perk = perk;
        }

        public boolean isSealed() {
            return this.applicationData.contains(SEALED_KEY);
        }

        public boolean setSealed(boolean sealed) {
            if (sealed) {
                this.applicationData.putBoolean(SEALED_KEY, true);
            } else {
                this.applicationData.remove(SEALED_KEY);
            }
            return true;
        }

        public AbstractPerk getPerk() {
            return this.perk;
        }

        public CompoundTag getPerkData() {
            return this.perkData;
        }

        public CompoundTag getApplicationData() {
            return this.applicationData;
        }

        private int getTotalAllocationCount() {
            int sum = 0;
            for (PerkAllocationType type : PerkAllocationType.values()) {
                sum += getAllocationCount(type);
            }
            return sum;
        }

        private int getAllocationCount(PerkAllocationType type) {
            CompoundTag metaData = getApplicationData();
            if (!metaData.contains(APPLICATION_KEYS, 10)) {
                return 0;
            }
            CompoundTag applicationMeta = metaData.getCompound(APPLICATION_KEYS);
            ListTag allocations = applicationMeta.getList(type.getSaveKey(), 10);
            return allocations.size();
        }

        public boolean isAllocated(PerkAllocationType type) {
            return this.applicationTypes.contains(type);
        }

        private PerkRemovalResult removeAllocation(PlayerPerkAllocation type, boolean simulate) {
            CompoundTag metaData = getApplicationData();
            if (!metaData.contains(APPLICATION_KEYS, 10)) {
                return PerkRemovalResult.FAILURE;
            }
            CompoundTag applicationMeta = metaData.getCompound(APPLICATION_KEYS);
            ListTag allocations = applicationMeta.getList(type.getType().getSaveKey(), 10);
            if (allocations.isEmpty()) {
                return PerkRemovalResult.FAILURE;
            }
            boolean removedMatch = false;
            UUID removeUUID = type.getLockUUID();
            for (int i = 0; i < allocations.size(); ++i) {
                CompoundTag tag = allocations.getCompound(i);
                UUID lockUUID = tag.getUUID("uuid");
                if (!lockUUID.equals(removeUUID)) continue;
                if (!simulate) {
                    allocations.remove(i);
                }
                removedMatch = true;
                break;
            }
            if (!removedMatch) {
                return PerkRemovalResult.FAILURE;
            }
            if (simulate && allocations.size() <= 1) {
                if (this.applicationTypes.size() > 1) {
                    return PerkRemovalResult.REMOVE_ALLOCATION_TYPE;
                }
                return PerkRemovalResult.REMOVE_PERK;
            }
            if (allocations.isEmpty()) {
                this.applicationTypes.remove(type.getType());
                if (this.applicationTypes.isEmpty()) {
                    return PerkRemovalResult.REMOVE_PERK;
                }
                return PerkRemovalResult.REMOVE_ALLOCATION_TYPE;
            }
            return PerkRemovalResult.REMOVE_ALLOCATION;
        }

        public boolean addAllocation(PlayerPerkAllocation type, boolean simulate) {
            String key;
            CompoundTag applicationMeta;
            CompoundTag metaData;
            if (!simulate) {
                this.applicationTypes.add(type.getType());
            }
            if (!(metaData = getApplicationData()).contains(APPLICATION_KEYS, 10)) {
                if (simulate) {
                    return true;
                }
                metaData.put(APPLICATION_KEYS, (Tag)new CompoundTag());
            }
            if (!(applicationMeta = metaData.getCompound(APPLICATION_KEYS)).contains(key = type.getType().getSaveKey(), 9)) {
                if (simulate) {
                    return true;
                }
                applicationMeta.put(key, (Tag)new ListTag());
            }
            ListTag allocations = applicationMeta.getList(key, 10);
            UUID newUUID = type.getLockUUID();
            CompoundTag newKeyTag = new CompoundTag();
            newKeyTag.putUUID("uuid", newUUID);
            if (allocations.isEmpty()) {
                if (!simulate) {
                    allocations.add(newKeyTag);
                }
                return true;
            }
            for (int i = 0; i < allocations.size(); ++i) {
                CompoundTag tag = allocations.getCompound(i);
                UUID lockUUID = tag.getUUID("uuid");
                if (!lockUUID.equals(newUUID)) continue;
                return false;
            }
            if (simulate) {
                return true;
            }
            return allocations.add(newKeyTag);
        }

        public Set<PerkAllocationType> getApplicationTypes() {
            return this.applicationTypes;
        }

        private CompoundTag serialize() {
            CompoundTag out = new CompoundTag();
            out.putString("perk", this.perk.getRegistryName().toString());
            out.put("perkData", (Tag)this.perkData);
            out.put("applicationData", (Tag)this.applicationData);
            int[] types = this.applicationTypes.stream().mapToInt(Enum::ordinal).toArray();
            out.putIntArray("applicationTypes", types);
            return out;
        }

        private static Optional<AppliedPerk> deserialize(CompoundTag tag, LogicalSide side) {
            ResourceLocation key = new ResourceLocation(tag.getString("perk"));
            return PerkTree.PERK_TREE.getPerk(side, key).map(AppliedPerk::new).map(appliedPerk -> {
                appliedPerk.perkData = tag.getCompound("perkData");
                appliedPerk.applicationData = tag.getCompound("applicationData");
                int[] types = tag.getIntArray("applicationTypes");
                appliedPerk.applicationTypes = IntStream.of(types).mapToObj(type -> PerkAllocationType.values()[type]).collect(Collectors.toSet());
                return appliedPerk;
            });
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            AppliedPerk that = (AppliedPerk)o;
            return Objects.equals(this.perk.getRegistryName(), that.perk.getRegistryName());
        }

        public int hashCode() {
            return Objects.hash(this.perk.getRegistryName());
        }
    }
}
