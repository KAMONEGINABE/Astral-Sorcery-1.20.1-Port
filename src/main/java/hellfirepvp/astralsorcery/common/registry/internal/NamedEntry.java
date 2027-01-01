package hellfirepvp.astralsorcery.common.registry.internal;

import net.minecraft.resources.ResourceLocation;

/**
 * Something that is registered under a name in a {@link ContentRegistry}.
 */
public abstract class NamedEntry {

    private ResourceLocation registryName = null;

    protected final void setRegistryName(ResourceLocation registryName) {
        this.registryName = registryName;
    }

    public final ResourceLocation getRegistryName() {
        return this.registryName;
    }
}
