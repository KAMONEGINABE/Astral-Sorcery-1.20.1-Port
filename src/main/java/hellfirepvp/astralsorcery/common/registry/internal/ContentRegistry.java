package hellfirepvp.astralsorcery.common.registry.internal;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds content of this mod by name. Filled once during common setup, the same on server and client.
 */
public class ContentRegistry<T extends NamedEntry> implements Iterable<T> {

    private final Map<ResourceLocation, T> entries = new LinkedHashMap<>();

    public <V extends T> V register(@Nonnull V entry) {
        if (this.entries.putIfAbsent(entry.getRegistryName(), entry) != null) {
            throw new IllegalArgumentException("Registered twice: " + entry.getRegistryName());
        }
        return entry;
    }

    @Nullable
    public T getValue(@Nullable ResourceLocation key) {
        return this.entries.get(key);
    }

    @Nonnull
    public Collection<T> getValues() {
        return Collections.unmodifiableCollection(this.entries.values());
    }

    @Override
    @Nonnull
    public Iterator<T> iterator() {
        return getValues().iterator();
    }
}
