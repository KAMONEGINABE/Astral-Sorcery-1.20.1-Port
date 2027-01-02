package hellfirepvp.astralsorcery.common.data.config.registry;

import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.data.config.registry.sets.FluidRarityEntry;
import hellfirepvp.astralsorcery.common.util.data.RandomUtils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** The liquids that can be found below chunks. */
public final class FluidRarityRegistry {

    /** Liquids of mods that aren't there are left out. */
    public static final List<String> DEFAULTS = List.of(
            "minecraft:water;2147483647;0;14000",
            "minecraft:lava;4000000;2000000;7500",
            "immersivepetroleum:crudeoil;2500000;1250000;5000",
            "immersivepetroleum:napalm;750000;375000;100",
            "industrialforegoing:essence;500000;250000;300",
            "industrialforegoing:sewage;10000000;5000000;250",
            "industrialforegoing:sludge;3000000;1500000;200",
            "mekanism:heavy_water;10000000;5000000;2500",
            "mekanismgenerators:fusion_fuel;1000000;500000;100",
            "bloodmagic:life_essence_fluid;5000000;2500000;250");

    private FluidRarityRegistry() {}

    @Nullable
    public static FluidRarityEntry getRandomEntry(@Nonnull Random random) {
        List<FluidRarityEntry> entries = CommonConfig.CONFIG.fluidRarities.get().stream()
                .map(FluidRarityEntry::deserialize).filter(Objects::nonNull).toList();
        return RandomUtils.getWeightedRandomEntry(entries, random, FluidRarityEntry::rarity);
    }
}
