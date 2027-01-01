package hellfirepvp.astralsorcery.common.data.config.base;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * A named section of a config file that is declared next to the code it configures.
 */
public abstract class ConfigEntry {

    private final String path;

    public ConfigEntry(String section) {
        this.path = section;
    }

    public final void accept(ForgeConfigSpec.Builder builder) {
        builder.push(this.path);
        createEntries(builder);
        builder.pop();
    }

    protected abstract void createEntries(ForgeConfigSpec.Builder builder);
}
