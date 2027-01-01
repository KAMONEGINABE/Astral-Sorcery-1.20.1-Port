package hellfirepvp.astralsorcery.common.perk.type;

import com.google.common.collect.Maps;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.reader.PerkAttributeReader;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.registry.internal.NamedEntry;
import hellfirepvp.astralsorcery.common.util.ReadWriteLockable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class PerkAttributeType
extends NamedEntry
implements ReadWriteLockable {
    protected static final Random rand = new Random();
    private final Map<LogicalSide, Set<UUID>> applicationCache = Maps.newHashMap();
    private final ReadWriteLock accessLock = new ReentrantReadWriteLock(true);
    private final boolean isOnlyMultiplicative;

    protected PerkAttributeType(ResourceLocation key) {
        this(key, false);
    }

    protected PerkAttributeType(ResourceLocation key, boolean isMultiplicative) {
        setRegistryName(key);
        this.isOnlyMultiplicative = isMultiplicative;
        init();
        attachListeners(MinecraftForge.EVENT_BUS);
    }

    public static PerkAttributeType makeDefault(ResourceLocation name, boolean isMultiplicative) {
        return new PerkAttributeType(name, isMultiplicative);
    }

    public boolean isMultiplicative() {
        return this.isOnlyMultiplicative;
    }

    public Component getTranslatedName() {
        return Component.translatable(getUnlocalizedName());
    }

    public String getUnlocalizedName() {
        return String.format("perk.attribute.%s.%s.name", getRegistryName().getNamespace(), getRegistryName().getPath());
    }

    protected void init() {
    }

    protected void attachListeners(IEventBus eventBus) {
    }

    protected LogicalSide getSide(Entity entity) {
        return entity.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
    }

    @Nullable
    public PerkAttributeReader getReader() {
        return (PerkAttributeReader)RegistriesAS.REGISTRY_PERK_ATTRIBUTE_READERS.getValue(getRegistryName());
    }

    @Nonnull
    public PerkAttributeModifier createModifier(float modifier, ModifierType mode) {
        if (isMultiplicative() && mode == ModifierType.ADDITION) {
            throw new IllegalArgumentException("Tried creating addition-modifier for a multiplicative-only modifier!");
        }
        return new PerkAttributeModifier(this, mode, modifier);
    }

    public void onApply(Player player, LogicalSide side, ModifierSource source) {
        write(() -> this.applicationCache.computeIfAbsent(side, s -> new HashSet<>()).add(player.getUUID()));
    }

    public void onRemove(Player player, LogicalSide side, boolean removedCompletely, ModifierSource source) {
        if (removedCompletely) {
            write(() -> this.applicationCache.getOrDefault(side, Collections.emptySet()).remove(player.getUUID()));
        }
    }

    public void onModeApply(Player player, ModifierType mode, LogicalSide side) {
    }

    public void onModeRemove(Player player, ModifierType mode, LogicalSide side, boolean removedCompletely) {
    }

    public boolean hasTypeApplied(Player player, LogicalSide side) {
        return (Boolean)read(() -> this.applicationCache.getOrDefault(side, Collections.emptySet()).contains(player.getUUID()));
    }

    private void clear(LogicalSide side) {
        write(() -> this.applicationCache.remove(side));
    }

    public static void clearCache(LogicalSide side) {
        for (PerkAttributeType type : RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES) {
            type.clear(side);
        }
    }

    @Override
    public ReadWriteLock getLock() {
        return this.accessLock;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        PerkAttributeType that = (PerkAttributeType)o;
        return Objects.equals(getRegistryName(), that.getRegistryName());
    }

    public int hashCode() {
        return getRegistryName().hashCode();
    }
}
