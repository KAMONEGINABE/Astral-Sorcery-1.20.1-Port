package hellfirepvp.astralsorcery.common.perk;

import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.perk.data.PerkTreeData;
import hellfirepvp.astralsorcery.common.perk.data.PreparedPerkTreeData;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import hellfirepvp.astralsorcery.common.util.SidedReference;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.function.Predicate;

public class PerkTree {
    public static final PerkTree PERK_TREE = new PerkTree();
    private PerkTreeData loadedPerkTree = null;
    private final SidedReference<PreparedPerkTreeData> treeData = new SidedReference<>();

    private PerkTree() {
    }

    public Optional<PreparedPerkTreeData> getData(LogicalSide side) {
        return this.treeData.getData(side);
    }

    public Optional<AbstractPerk> getPerk(LogicalSide side, ResourceLocation key) {
        return getPerk(side, (AbstractPerk perk) -> key.equals(perk.getRegistryName()));
    }

    public Optional<AbstractPerk> getPerk(LogicalSide side, Predicate<AbstractPerk> test) {
        return getData(side).flatMap(data -> data.getPerk(test));
    }

    public Optional<? extends AbstractPerk> getPerk(LogicalSide side, float x, float y) {
        return getData(side).flatMap(data -> data.getPerk(x, y));
    }

    @Nullable
    public RootPerk getRootPerk(LogicalSide side, @Nullable ResourceLocation constellationKey) {
        IConstellation constellation = constellationKey == null
                ? null : ConstellationRegistry.getConstellation(constellationKey);
        return constellation == null ? null
                : getData(side).map(data -> data.getRootPerk(constellation)).orElse(null);
    }

    public Collection<AbstractPerk> getConnectedPerks(LogicalSide side, AbstractPerk perk) {
        return getData(side).map(data -> data.getConnectedPerks(perk)).orElse(Collections.emptyList());
    }

    public Collection<PerkTreePoint<?>> getPerkPoints(LogicalSide side) {
        return getData(side).map(PreparedPerkTreeData::getPerkPoints).orElse(Collections.emptyList());
    }

    @OnlyIn(Dist.CLIENT)
    public Collection<Tuple<AbstractPerk, AbstractPerk>> getConnections() {
        return getData(LogicalSide.CLIENT).map(PreparedPerkTreeData::getConnections).orElse(Collections.emptyList());
    }

    public Optional<Long> getVersion(LogicalSide side) {
        return getData(side).map(PreparedPerkTreeData::getVersion);
    }

    public void updateOriginPerkTree(PerkTreeData perkTree) {
        this.loadedPerkTree = perkTree;
    }

    public Optional<Collection<JsonObject>> getLoginPerkData() {
        return Optional.ofNullable(this.loadedPerkTree).map(PerkTreeData::getAsDataTree);
    }

    @OnlyIn(Dist.CLIENT)
    public void receivePerkTree(PreparedPerkTreeData serverTreeData) {
        updateTreeData(LogicalSide.CLIENT, serverTreeData);
    }

    public void clearCache(LogicalSide side) {
        getData(side).ifPresent(data -> data.clearPerkCache(side));
        updateTreeData(side, null);
    }

    public void setupServerPerkTree() {
        if (this.loadedPerkTree != null) {
            updateTreeData(LogicalSide.SERVER, this.loadedPerkTree.prepare());
            AstralSorcery.log.info("Loaded PerkTree!");
        } else {
            AstralSorcery.log.info("No PerkTree data found!");
        }
    }

    private void updateTreeData(LogicalSide side, @Nullable PreparedPerkTreeData newData) {
        this.treeData.getData(side).ifPresent(data -> data.getPerkPoints().stream().map(PerkTreePoint::getPerk).forEach(perk -> perk.invalidate(side)));
        this.treeData.setData(side, newData);
        if (newData != null) {
            newData.getPerkPoints().stream().map(PerkTreePoint::getPerk).forEach(perk -> perk.validate(side));
        }
    }
}
