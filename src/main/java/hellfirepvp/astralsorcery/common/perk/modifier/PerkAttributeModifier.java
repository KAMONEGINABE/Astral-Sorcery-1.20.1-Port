package hellfirepvp.astralsorcery.common.perk.modifier;

import com.google.common.base.Preconditions;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Maps;
import com.google.common.collect.Table;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.PerkConverter;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import hellfirepvp.astralsorcery.common.registry.internal.NamedEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.Objects;

public class PerkAttributeModifier
extends NamedEntry {
    private static long counter = 0L;
    protected ResourceLocation comparisonKey;
    protected final ModifierType mode;
    protected final PerkAttributeType attributeType;
    protected float value;
    private boolean absolute = false;
    private final Map<PerkConverter, Table<PerkAttributeType, ModifierType, PerkAttributeModifier>> cachedConverters = Maps.newHashMap();

    public PerkAttributeModifier(PerkAttributeType type, ModifierType mode, float value) {
        Preconditions.checkNotNull(type, (Object)"Perk attribute type must not be null!");
        Preconditions.checkNotNull((mode), (Object)"Modifier type must not be null!");
        this.comparisonKey = AstralSorcery.key("generic_perk_modifier_" + counter++);
        this.attributeType = type;
        this.mode = mode;
        this.value = value;
        initModifier();
    }

    public PerkAttributeModifier(ResourceLocation persistentKey, PerkAttributeType type, ModifierType mode, float value) {
        this.comparisonKey = persistentKey;
        this.attributeType = type;
        this.mode = mode;
        this.value = value;
        setRegistryName(persistentKey);
        initModifier();
    }

    public ResourceLocation getComparisonKey() {
        return this.comparisonKey;
    }

    protected void initModifier() {
    }

    protected void setAbsolute() {
        this.absolute = true;
    }

    @Nonnull
    public PerkAttributeModifier convertModifier(PerkAttributeType type, ModifierType mode, float value) {
        if (this.absolute) {
            return this;
        }
        PerkAttributeModifier mod = createModifier(type, mode, value);
        mod.comparisonKey = this.comparisonKey;
        return mod;
    }

    @Nonnull
    public PerkAttributeModifier gainAsExtraModifier(PerkConverter converter, PerkAttributeType type, ModifierType mode, float value) {
        PerkAttributeModifier modifier = getCachedAttributeModifier(converter, type, mode);
        if (modifier == null) {
            modifier = createModifier(type, mode, value);
            modifier.setAbsolute();
            addModifierToCache(converter, type, mode, modifier);
        }
        return modifier;
    }

    @Nullable
    protected PerkAttributeModifier getCachedAttributeModifier(PerkConverter converter, PerkAttributeType type, ModifierType mode) {
        Table cachedModifiers = this.cachedConverters.computeIfAbsent(converter, c -> HashBasedTable.create());
        return (PerkAttributeModifier)(cachedModifiers.get(type, mode));
    }

    protected void addModifierToCache(PerkConverter converter, PerkAttributeType type, ModifierType mode, PerkAttributeModifier modifier) {
        Table cachedModifiers = this.cachedConverters.computeIfAbsent(converter, c -> HashBasedTable.create());
        cachedModifiers.put(type, mode, modifier);
    }

    @Nonnull
    protected PerkAttributeModifier createModifier(PerkAttributeType type, ModifierType mode, float value) {
        return type.createModifier(value, mode);
    }

    @Deprecated
    public final float getRawValue() {
        return this.value;
    }

    public float getValue(Player player, PlayerProgress progress) {
        return getRawValue();
    }

    @OnlyIn(Dist.CLIENT)
    public float getValueForDisplay(Player player, PlayerProgress progress) {
        return getValue(player, progress);
    }

    public ModifierType getMode() {
        return this.mode;
    }

    public PerkAttributeType getAttributeType() {
        return this.attributeType;
    }

    protected String getUnlocalizedAttributeName() {
        return getAttributeType().getUnlocalizedName();
    }

    @OnlyIn(Dist.CLIENT)
    public boolean hasDisplayString() {
        return I18n.exists(getAttributeType().getUnlocalizedName());
    }

    @OnlyIn(Dist.CLIENT)
    public String getLocalizedAttributeValue() {
        return getMode().stringifyValue(getValueForDisplay(Minecraft.getInstance().player, ResearchHelper.getClientProgress()));
    }

    @OnlyIn(Dist.CLIENT)
    public String getLocalizedModifierName() {
        return I18n.get(getMode().getUnlocalizedModifierName(getValueForDisplay(Minecraft.getInstance().player, ResearchHelper.getClientProgress())), (Object[])new Object[0]);
    }

    @OnlyIn(Dist.CLIENT)
    public String getAttributeDisplayFormat() {
        return I18n.get("perk.modifier.astralsorcery.format", (Object[])new Object[0]);
    }

    @Nullable
    @OnlyIn(Dist.CLIENT)
    public String getLocalizedDisplayString() {
        if (!hasDisplayString()) {
            return null;
        }
        return String.format(getAttributeDisplayFormat(), getLocalizedAttributeValue(), getLocalizedModifierName(), I18n.get(getUnlocalizedAttributeName(), (Object[])new Object[0]));
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || ((this)).getClass() != o.getClass()) {
            return false;
        }
        PerkAttributeModifier that = (PerkAttributeModifier)(o);
        return this.comparisonKey.equals(that.comparisonKey);
    }

    public int hashCode() {
        return Objects.hashCode(this.comparisonKey);
    }
}
