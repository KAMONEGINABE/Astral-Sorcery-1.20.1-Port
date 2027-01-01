package hellfirepvp.astralsorcery.common.perk;

import com.google.common.collect.Lists;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import hellfirepvp.astralsorcery.common.util.ReadWriteLockable;
import hellfirepvp.astralsorcery.common.util.log.LogCategory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

public class PerkAttributeMap
implements ReadWriteLockable {
    private final ReadWriteLock accessLock = new ReentrantReadWriteLock(true);
    private final LogicalSide side;
    private final Map<PerkAttributeType, List<PerkAttributeModifier>> modifiers = Collections.synchronizedMap(new HashMap<>());
    private final List<PerkConverter> converters = new ArrayList<PerkConverter>();

    PerkAttributeMap(LogicalSide side) {
        this.side = side;
    }

    Collection<PerkAttributeModifier> applyModifier(@Nonnull Player player, @Nonnull PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
        PlayerProgress prog = ResearchHelper.getProgress(player, this.side);
        ArrayList<PerkAttributeModifier> added = new ArrayList<PerkAttributeModifier>();
        ArrayList modify = Lists.newArrayList();
        modify.add(modifier);
        modify.addAll(gainModifiers(player, prog, modifier, owningSource));
        Iterator iterator = modify.iterator();
        while (iterator.hasNext()) {
            PerkAttributeModifier mod;
            PerkAttributeModifier preMod = mod = (PerkAttributeModifier)(iterator.next());
            LogCategory.PERKS.info(() -> "Applying unique modifier " + preMod.getComparisonKey());
            PerkAttributeModifier postMod = mod = convertModifier(player, prog, mod, owningSource);
            LogCategory.PERKS.info(() -> "Applying converted modifier " + postMod.getComparisonKey());
            if (cacheModifier(player, mod.getAttributeType(), mod)) {
                added.add(mod);
                continue;
            }
            LogCategory.PERKS.warn(() -> "Could not apply modifier " + postMod.getComparisonKey() + " - already applied!");
        }
        return added;
    }

    private boolean cacheModifier(Player player, PerkAttributeType type, PerkAttributeModifier modifier) {
        boolean noModifiers = getModifiersByType(type, modifier.getMode()).isEmpty();
        List modifiers = this.modifiers.computeIfAbsent(type, t -> Lists.newArrayList());
        if (modifiers.contains(modifier)) {
            return false;
        }
        if (noModifiers) {
            type.onModeApply(player, modifier.getMode(), this.side);
        }
        return modifiers.add(modifier);
    }

    Collection<PerkAttributeModifier> removeModifier(@Nonnull Player player, @Nonnull PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
        PlayerProgress prog = ResearchHelper.getProgress(player, this.side);
        ArrayList<PerkAttributeModifier> removed = new ArrayList<PerkAttributeModifier>();
        ArrayList modify = Lists.newArrayList();
        modify.add(modifier);
        modify.addAll(gainModifiers(player, prog, modifier, owningSource));
        Iterator iterator = modify.iterator();
        while (iterator.hasNext()) {
            PerkAttributeModifier mod;
            PerkAttributeModifier preMod = mod = (PerkAttributeModifier)(iterator.next());
            LogCategory.PERKS.info(() -> "Removing unique modifier " + preMod.getComparisonKey());
            PerkAttributeModifier postMod = mod = convertModifier(player, prog, mod, owningSource);
            LogCategory.PERKS.info(() -> "Removing converted modifier " + postMod.getComparisonKey());
            if (dropModifier(player, mod.getAttributeType(), mod)) {
                removed.add(mod);
                continue;
            }
            LogCategory.PERKS.warn(() -> "Could not remove modifier " + postMod.getComparisonKey() + " - not applied!");
        }
        return removed;
    }

    private boolean dropModifier(Player player, PerkAttributeType type, PerkAttributeModifier modifier) {
        if (this.modifiers.computeIfAbsent(type, t -> Lists.newArrayList()).remove(modifier)) {
            boolean completelyRemoved = this.modifiers.get(type).isEmpty();
            if (getModifiersByType(type, modifier.getMode()).isEmpty()) {
                type.onModeRemove(player, modifier.getMode(), this.side, completelyRemoved);
            }
            return true;
        }
        return false;
    }

    @Nonnull
    private PerkAttributeModifier convertModifier(@Nonnull Player player, @Nonnull PlayerProgress progress, @Nonnull PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
        for (PerkConverter converter : this.converters) {
            modifier = converter.convertModifier(player, progress, modifier, owningSource);
        }
        return modifier;
    }

    @Nonnull
    private Collection<PerkAttributeModifier> gainModifiers(@Nonnull Player player, @Nonnull PlayerProgress progress, @Nonnull PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
        ArrayList modifiers = Lists.newArrayList();
        for (PerkConverter converter : this.converters) {
            modifiers.addAll(converter.gainExtraModifiers(player, progress, modifier, owningSource));
        }
        return modifiers;
    }

    boolean applyConverter(Player player, PerkConverter converter) {
        assertConvertersModifiable();
        LogCategory.PERKS.info(() -> "Try adding converter " + converter.getRegistryName() + " on " + this.side.name());
        if (this.converters.contains(converter)) {
            return false;
        }
        this.converters.add(converter);
        converter.onApply(player, this.side);
        LogCategory.PERKS.info(() -> "Added converter " + converter.getRegistryName());
        return true;
    }

    boolean removeConverter(Player player, PerkConverter converter) {
        assertConvertersModifiable();
        LogCategory.PERKS.info(() -> "Try removing converter " + converter.getRegistryName() + " on " + this.side.name());
        if (this.converters.remove(converter)) {
            converter.onRemove(player, this.side);
            LogCategory.PERKS.info(() -> "Removed converter " + converter.getRegistryName());
            return true;
        }
        return false;
    }

    void assertConvertersModifiable() {
        int appliedModifiers = 0;
        for (List<PerkAttributeModifier> modifiers : this.modifiers.values()) {
            appliedModifiers += modifiers.size();
        }
        if (appliedModifiers > 0) {
            LogCategory.PERKS.warn(() -> "Following modifiers are still applied on " + this.side.name() + " while trying to modify converters:");
            for (List<PerkAttributeModifier> modifiers : this.modifiers.values()) {
                for (PerkAttributeModifier modifier : modifiers) {
                    LogCategory.PERKS.warn(() -> "Modifier: " + modifier.getComparisonKey());
                }
            }
            throw new IllegalStateException("Trying to modify PerkConverters while modifiers are applied!");
        }
    }

    public boolean hasModifiers(PerkAttributeType type) {
        return read(() -> !this.modifiers.getOrDefault(type, Collections.emptyList()).isEmpty());
    }

    private List<PerkAttributeModifier> getModifiersByType(PerkAttributeType type, ModifierType mode) {
        return this.modifiers.computeIfAbsent(type, t -> Lists.newArrayList()).stream().filter(mod -> mod.getMode() == mode).collect(Collectors.toList());
    }

    public float getModifier(Player player, PlayerProgress progress, PerkAttributeType type) {
        return getModifier(player, progress, type, EnumSet.allOf(ModifierType.class));
    }

    public float getModifier(Player player, PlayerProgress progress, PerkAttributeType type, ModifierType mode) {
        return getModifier(player, progress, type, EnumSet.of(mode));
    }

    public float getModifier(Player player, PlayerProgress progress, PerkAttributeType type, Collection<ModifierType> applicableModes) {
        float perkEffectModifier = !type.equals(PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT) ? getModifier(player, progress, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT) : 1.0f;
        return read(() -> {
            float mod = 1.0f;
            if (applicableModes.contains(ModifierType.ADDITION)) {
                for (PerkAttributeModifier perkAttributeModifier : getModifiersByType(type, ModifierType.ADDITION)) {
                    mod += perkAttributeModifier.getValue(player, progress) * perkEffectModifier;
                }
            }
            if (applicableModes.contains(ModifierType.ADDED_MULTIPLY)) {
                float multiply = mod;
                for (PerkAttributeModifier modifier : getModifiersByType(type, ModifierType.ADDED_MULTIPLY)) {
                    mod += multiply * (modifier.getValue(player, progress) * perkEffectModifier);
                }
            }
            if (applicableModes.contains(ModifierType.STACKING_MULTIPLY)) {
                for (PerkAttributeModifier perkAttributeModifier : getModifiersByType(type, ModifierType.STACKING_MULTIPLY)) {
                    mod *= (perkAttributeModifier.getValue(player, progress) - 1.0f) * perkEffectModifier + 1.0f;
                }
            }
            return Float.valueOf(mod);
        }).floatValue();
    }

    public float modifyValue(Player player, PlayerProgress progress, PerkAttributeType type, float value) {
        float perkEffectModifier = !type.equals(PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT) ? modifyValue(player, progress, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT, 1.0f) : 1.0f;
        return read(() -> {
            float val = value;
            for (PerkAttributeModifier mod : getModifiersByType(type, ModifierType.ADDITION)) {
                val += mod.getValue(player, progress) * perkEffectModifier;
            }
            float multiply = val;
            for (PerkAttributeModifier mod : getModifiersByType(type, ModifierType.ADDED_MULTIPLY)) {
                val += multiply * (mod.getValue(player, progress) * perkEffectModifier);
            }
            for (PerkAttributeModifier mod : getModifiersByType(type, ModifierType.STACKING_MULTIPLY)) {
                val *= (mod.getValue(player, progress) - 1.0f) * perkEffectModifier + 1.0f;
            }
            return Float.valueOf(val);
        }).floatValue();
    }

    @Override
    public ReadWriteLock getLock() {
        return this.accessLock;
    }
}
