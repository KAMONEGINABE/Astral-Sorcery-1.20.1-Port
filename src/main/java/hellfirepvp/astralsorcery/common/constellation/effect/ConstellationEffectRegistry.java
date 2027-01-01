package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The rituals of the constellations. */
public final class ConstellationEffectRegistry {

    /** Entities with this tag also spawn where the Lucerna or Armara ritual keeps others from spawning. */
    public static final String ENTITY_TAG_LUCERNA_SKIP_ENTITY = "skip.spawn.deny";

    private static final Map<ResourceLocation, Supplier<ConstellationEffect>> REGISTRY = new HashMap<>();

    private ConstellationEffectRegistry() {}

    public static void init() {
        register(ConstellationsAS.AEVITAS, CEffectAevitas::new);
        register(ConstellationsAS.ARMARA, CEffectArmara::new);
        register(ConstellationsAS.BOOTES, CEffectBootes::new);
        register(ConstellationsAS.DISCIDIA, CEffectDiscidia::new);
        register(ConstellationsAS.EVORSIO, CEffectEvorsio::new);
        register(ConstellationsAS.FORNAX, CEffectFornax::new);
        register(ConstellationsAS.HOROLOGIUM, CEffectHorologium::new);
        register(ConstellationsAS.LUCERNA, CEffectLucerna::new);
        register(ConstellationsAS.MINERALIS, CEffectMineralis::new);
        register(ConstellationsAS.OCTANS, CEffectOctans::new);
        register(ConstellationsAS.PELOTRIO, CEffectPelotrio::new);
        register(ConstellationsAS.VICIO, CEffectVicio::new);
    }

    private static void register(@Nonnull IWeakConstellation constellation,
                                 @Nonnull Supplier<ConstellationEffect> factory) {
        REGISTRY.put(constellation.getRegistryName(), factory);
    }

    public static void createConfigEntries(@Nonnull ForgeConfigSpec.Builder builder) {
        for (ConstellationEffect.Config config : List.of(CEffectAevitas.CONFIG, CEffectArmara.CONFIG,
                CEffectBootes.CONFIG, CEffectDiscidia.CONFIG, CEffectEvorsio.CONFIG, CEffectFornax.CONFIG,
                CEffectHorologium.CONFIG, CEffectLucerna.CONFIG, CEffectMineralis.CONFIG, CEffectOctans.CONFIG,
                CEffectPelotrio.CONFIG, CEffectVicio.CONFIG)) {
            config.build(builder);
        }
    }

    @Nullable
    public static ConstellationEffect createInstance(@Nullable IWeakConstellation constellation) {
        Supplier<ConstellationEffect> factory = constellation != null
                ? REGISTRY.get(constellation.getRegistryName()) : null;
        return factory != null ? factory.get() : null;
    }
}
