package hellfirepvp.astralsorcery.common.perk.modifier;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Maps;
import com.google.common.collect.Table;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.PerkConverter;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DynamicAttributeModifier
extends PerkAttributeModifier {
    private final UUID uuid;
    private PerkAttributeModifier actualModifier = null;
    private static final Map<UUID, Map<PerkConverter, Table<PerkAttributeType, ModifierType, PerkAttributeModifier>>> gemConverterCache = Maps.newHashMap();

    public DynamicAttributeModifier(UUID uniqueId, PerkAttributeType type, ModifierType mode, float value) {
        super(type, mode, value);
        this.uuid = uniqueId;
    }

    @Override
    protected void initModifier() {
        super.initModifier();
        setAbsolute();
    }

    @Override
    @Nonnull
    public PerkAttributeModifier convertModifier(PerkAttributeType type, ModifierType mode, float value) {
        PerkAttributeModifier mod = super.convertModifier(type, mode, value);
        return new DynamicAttributeModifier(getUniqueId(), mod.getAttributeType(), mod.getMode(), mod.getRawValue());
    }

    @Override
    @Nullable
    protected PerkAttributeModifier getCachedAttributeModifier(PerkConverter converter, PerkAttributeType type, ModifierType mode) {
        Map<PerkConverter, Table<PerkAttributeType, ModifierType, PerkAttributeModifier>> modifierCache = gemConverterCache.computeIfAbsent(getUniqueId(), u -> new HashMap<>());
        Table<PerkAttributeType, ModifierType, PerkAttributeModifier> cachedModifiers = modifierCache.computeIfAbsent(converter, c -> HashBasedTable.create());
        return cachedModifiers.get(type, mode);
    }

    @Override
    protected void addModifierToCache(PerkConverter converter, PerkAttributeType type, ModifierType mode, PerkAttributeModifier modifier) {
        Map<PerkConverter, Table<PerkAttributeType, ModifierType, PerkAttributeModifier>> modifierCache = gemConverterCache.computeIfAbsent(getUniqueId(), u -> new HashMap<>());
        Table<PerkAttributeType, ModifierType, PerkAttributeModifier> cachedModifiers = modifierCache.computeIfAbsent(converter, c -> HashBasedTable.create());
        cachedModifiers.put(type, mode, modifier);
    }

    private boolean resolveModifier() {
        if (this.actualModifier != null) {
            return true;
        }
        this.actualModifier = this.attributeType.createModifier(this.value, this.mode);
        this.actualModifier.setAbsolute();
        return true;
    }

    @Override
    public float getValue(Player player, PlayerProgress progress) {
        if (!resolveModifier()) {
            return super.getValue(player, progress);
        }
        return this.actualModifier.getValue(player, progress);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public float getValueForDisplay(Player player, PlayerProgress progress) {
        if (!resolveModifier()) {
            return super.getValueForDisplay(player, progress);
        }
        return this.actualModifier.getValueForDisplay(player, progress);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public String getAttributeDisplayFormat() {
        if (!resolveModifier()) {
            return super.getAttributeDisplayFormat();
        }
        return this.actualModifier.getAttributeDisplayFormat();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public String getUnlocalizedAttributeName() {
        if (!resolveModifier()) {
            return super.getUnlocalizedAttributeName();
        }
        return this.actualModifier.getUnlocalizedAttributeName();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean hasDisplayString() {
        if (!resolveModifier()) {
            return super.hasDisplayString();
        }
        return this.actualModifier.hasDisplayString();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public String getLocalizedAttributeValue() {
        if (!resolveModifier()) {
            return super.getLocalizedAttributeValue();
        }
        return this.actualModifier.getLocalizedAttributeValue();
    }

    @Override
    @Nullable
    @OnlyIn(Dist.CLIENT)
    public String getLocalizedDisplayString() {
        if (!resolveModifier()) {
            return super.getLocalizedDisplayString();
        }
        return this.actualModifier.getLocalizedDisplayString();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public String getLocalizedModifierName() {
        if (!resolveModifier()) {
            return super.getLocalizedModifierName();
        }
        return this.actualModifier.getLocalizedModifierName();
    }

    public UUID getUniqueId() {
        return this.uuid;
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", getUniqueId());
        tag.putString("type", getAttributeType().getRegistryName().toString());
        tag.putInt("mode", getMode().ordinal());
        tag.putFloat("baseValue", this.value);
        return tag;
    }

    @Nullable
    public static DynamicAttributeModifier deserialize(CompoundTag tag) {
        PerkAttributeType attrType = (PerkAttributeType)RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValue(new ResourceLocation(tag.getString("type")));
        if (attrType == null) {
            return null;
        }
        UUID id = tag.getUUID("id");
        ModifierType mode = ModifierType.values()[tag.getInt("mode")];
        float val = tag.getFloat("baseValue");
        return new DynamicAttributeModifier(id, attrType, mode, val);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || ((this)).getClass() != o.getClass()) {
            return false;
        }
        DynamicAttributeModifier that = (DynamicAttributeModifier)(o);
        return this.uuid.equals(that.uuid);
    }

    @Override
    public int hashCode() {
        return this.uuid.hashCode();
    }
}
