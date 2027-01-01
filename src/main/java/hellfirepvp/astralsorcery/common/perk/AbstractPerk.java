package hellfirepvp.astralsorcery.common.perk;

import com.google.common.collect.Lists;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.data.research.PerkAllocationType;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import hellfirepvp.astralsorcery.common.util.CacheEventBus;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

public class AbstractPerk
implements ModifierSource {
    protected static final Random rand = new Random();
    public static final PerkCategory CATEGORY_BASE = new PerkCategory("base", ChatFormatting.WHITE);
    public static final PerkCategory CATEGORY_ROOT = new PerkCategory("root", ChatFormatting.WHITE);
    public static final PerkCategory CATEGORY_MAJOR = new PerkCategory("major", ChatFormatting.WHITE);
    public static final PerkCategory CATEGORY_KEY = new PerkCategory("key", ChatFormatting.GOLD);
    public static final PerkCategory CATEGORY_EPIPHANY = new PerkCategory("epiphany", ChatFormatting.GOLD);
    public static final PerkCategory CATEGORY_FOCUS = new PerkCategory("focus", ChatFormatting.GOLD);
    private final ResourceLocation registryName;
    private final CacheEventBus busWrapper;
    protected final Point2D.Float offset;
    private String unlocalizedKey;
    private PerkCategory category = CATEGORY_BASE;
    private boolean hiddenUnlessAllocated = false;
    private PerkTreePoint<? extends AbstractPerk> treePoint = null;
    private ResourceLocation customPerkType = null;
    private List<MutableComponent> tooltipCache = null;
    private boolean cacheTooltip = true;

    public AbstractPerk(ResourceLocation name, float x, float y) {
        this.registryName = name;
        this.busWrapper = CacheEventBus.of(MinecraftForge.EVENT_BUS);
        this.offset = new Point2D.Float(x, y);
        this.unlocalizedKey = String.format("perk.%s.%s", name.getNamespace(), name.getPath());
    }

    protected PerkTreePoint<? extends AbstractPerk> initPerkTreePoint() {
        return new PerkTreePoint<AbstractPerk>(this, getOffset());
    }

    protected void invalidate(LogicalSide side) {
        this.busWrapper.unregisterAll();
        PerkCooldownHelper.removePerkCooldowns(side, this);
    }

    protected void validate(LogicalSide side) {
        attachListeners(side, this.busWrapper);
    }

    protected void attachListeners(LogicalSide side, IEventBus bus) {
    }

    @Nonnull
    public Point2D.Float getOffset() {
        return this.offset;
    }

    public final PerkTreePoint<? extends AbstractPerk> getPoint() {
        if (this.treePoint == null) {
            this.treePoint = initPerkTreePoint();
        }
        return this.treePoint;
    }

    public ResourceLocation getRegistryName() {
        return this.registryName;
    }

    public <T> T setCategory(PerkCategory category) {
        this.category = category;
        return (T)this;
    }

    public <T> T setHiddenUnlessAllocated(boolean hiddenUnlessAllocated) {
        this.hiddenUnlessAllocated = hiddenUnlessAllocated;
        return (T)this;
    }

    @Override
    public boolean canApplySource(Player player, LogicalSide dist) {
        return !ResearchHelper.getProgress(player, dist).getPerkData().isPerkSealed(this);
    }

    @Override
    public final void onApply(Player player, LogicalSide dist) {
        applyPerkLogic(player, dist);
    }

    @Override
    public final void onRemove(Player player, LogicalSide dist) {
        removePerkLogic(player, dist);
    }

    protected void applyPerkLogic(Player player, LogicalSide dist) {
    }

    protected void removePerkLogic(Player player, LogicalSide dist) {
    }

    protected LogicalSide getSide(Entity entity) {
        return entity.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
    }

    @Nullable
    public CompoundTag getPerkData(Player player, LogicalSide dist) {
        return ResearchHelper.getProgress(player, dist).getPerkData().getData(this);
    }

    public void onUnlockPerkServer(@Nullable Player player, PerkAllocationType allocationType, PlayerProgress progress, CompoundTag dataStorage) {
    }

    public void onRemovePerkServer(Player player, PerkAllocationType allocationType, PlayerProgress progress, CompoundTag dataStorage) {
    }

    public <T extends AbstractPerk> T setName(String name) {
        this.unlocalizedKey = name;
        return (T)this;
    }

    @Nonnull
    public PerkCategory getCategory() {
        return this.category;
    }

    public AllocationStatus getPerkStatus(@Nullable Player player, LogicalSide side) {
        if (player == null) {
            return AllocationStatus.UNALLOCATED;
        }
        PlayerProgress progress = ResearchHelper.getProgress(player, side);
        if (!progress.isValid()) {
            return AllocationStatus.UNALLOCATED;
        }
        PlayerPerkData perkData = progress.getPerkData();
        if (perkData.hasPerkAllocation(this, PerkAllocationType.UNLOCKED)) {
            return AllocationStatus.ALLOCATED;
        }
        if (perkData.hasPerkAllocation(this)) {
            return AllocationStatus.GRANTED;
        }
        return mayUnlockPerk(progress, player) ? AllocationStatus.UNLOCKABLE : AllocationStatus.UNALLOCATED;
    }

    public boolean mayUnlockPerk(PlayerProgress progress, Player player) {
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.hasFreeAllocationPoint(player, getSide(player))) {
            return false;
        }
        for (AbstractPerk otherPerks : PerkTree.PERK_TREE.getConnectedPerks(getSide(player), this)) {
            if (!perkData.hasPerkAllocation(otherPerks, PerkAllocationType.UNLOCKED)) continue;
            return true;
        }
        return false;
    }

    @OnlyIn(Dist.CLIENT)
    public boolean isVisible(PlayerProgress progress, Player player) {
        return !this.hiddenUnlessAllocated || progress.getPerkData().hasPerkAllocation(this);
    }

    public MutableComponent getName() {
        return Component.translatable(this.unlocalizedKey + ".name").withStyle(getCategory().getTextFormatting());
    }

    @Nonnull
    @OnlyIn(Dist.CLIENT)
    public Collection<MutableComponent> getDescription() {
        ArrayList<MutableComponent> toolTip = new ArrayList<MutableComponent>();
        if (I18n.exists((this.unlocalizedKey + ".desc.1"))) {
            int count = 1;
            while (I18n.exists((this.unlocalizedKey + ".desc." + count))) {
                toolTip.add(Component.translatable(this.unlocalizedKey + ".desc." + count));
                ++count;
            }
            toolTip.add(Component.literal(""));
        } else if (I18n.exists((this.unlocalizedKey + ".desc"))) {
            toolTip.add(Component.translatable(this.unlocalizedKey + ".desc"));
            toolTip.add(Component.literal(""));
        }
        return toolTip;
    }

    protected void disableTooltipCaching() {
        this.cacheTooltip = false;
        this.tooltipCache = null;
    }

    @OnlyIn(Dist.CLIENT)
    public final Collection<MutableComponent> getLocalizedTooltip() {
        if (this.cacheTooltip && this.tooltipCache != null) {
            return this.tooltipCache;
        }
        this.tooltipCache = Lists.newArrayList();
        if (!(this instanceof ProgressGatedPerk) || ((ProgressGatedPerk)this).canSeeClient()) {
            this.tooltipCache.add(getName());
            int prevLength = this.tooltipCache.size();
            boolean shouldAdd = addLocalizedTooltip(this.tooltipCache);
            if (shouldAdd && prevLength != this.tooltipCache.size()) {
                this.tooltipCache.add(Component.literal(""));
            }
            this.tooltipCache.addAll(getDescription());
        } else {
            this.tooltipCache.add(Component.translatable("perk.info.astralsorcery.missing_progress").withStyle(ChatFormatting.RED));
        }
        return this.tooltipCache;
    }

    @OnlyIn(Dist.CLIENT)
    public boolean addLocalizedTooltip(Collection<MutableComponent> tooltip) {
        return false;
    }

    @Nullable
    @OnlyIn(Dist.CLIENT)
    public Collection<MutableComponent> getSource() {
        String modid = getRegistryName().getNamespace();
        ModContainer mod = ModList.get().getModContainerById(modid).orElse(null);
        if (mod != null) {
            return Lists.newArrayList(Component.literal(mod.getModInfo().getDisplayName()));
        }
        return null;
    }

    public void clearCaches(LogicalSide side) {
    }

    @OnlyIn(Dist.CLIENT)
    public void clearClientTextCaches() {
        this.tooltipCache = null;
    }

    @Override
    public ResourceLocation getProviderName() {
        return ModifierManager.PERK_PROVIDER_KEY;
    }

    @Override
    public boolean isEqual(ModifierSource other) {
        return equals(other);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbstractPerk)) {
            return false;
        }
        AbstractPerk that = (AbstractPerk)o;
        return Objects.equals(getRegistryName(), that.getRegistryName());
    }

    public int hashCode() {
        return Objects.hash(getRegistryName());
    }

    public void deserializeData(JsonObject perkData) {
    }

    public void serializeData(JsonObject perkData) {
    }

    @Nullable
    public final ResourceLocation getCustomPerkType() {
        return this.customPerkType;
    }

    public final void setCustomPerkType(ResourceLocation customPerkType) {
        this.customPerkType = customPerkType;
    }

    public final JsonObject serializePerk() {
        JsonObject data = new JsonObject();
        data.addProperty("registry_name", getRegistryName().toString());
        if (getCustomPerkType() != null) {
            data.addProperty("perk_class", getCustomPerkType().toString());
        }
        data.addProperty("x", (Number)Float.valueOf(getOffset().x));
        data.addProperty("y", (Number)Float.valueOf(getOffset().y));
        data.addProperty("name", this.unlocalizedKey);
        data.addProperty("hiddenUnlessAllocated", Boolean.valueOf(this.hiddenUnlessAllocated));
        JsonObject perkData = new JsonObject();
        serializeData(perkData);
        data.add("data", (JsonElement)perkData);
        return data;
    }

    public static class PerkCategory {
        private final MutableComponent name;
        private final ChatFormatting color;

        public PerkCategory(@Nonnull String unlocName, @Nonnull ChatFormatting color) {
            this.name = Component.translatable("perk.category.astralsorcery." + unlocName + ".name");
            this.color = color;
        }

        public ChatFormatting getTextFormatting() {
            return this.color;
        }

        public MutableComponent getName() {
            return this.name;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            PerkCategory that = (PerkCategory)o;
            return Objects.equals(this.name, that.name);
        }

        public int hashCode() {
            return Objects.hash(this.name);
        }
    }
}
