/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.data.config;

import hellfirepvp.astralsorcery.common.registry.RegistryPerks;
import hellfirepvp.astralsorcery.common.auxiliary.TileAcceleration;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectRegistry;
import hellfirepvp.astralsorcery.common.util.log.LogCategory;
import hellfirepvp.astralsorcery.common.data.config.registry.FluidRarityRegistry;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTreeBeacon;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Common config (synced server → client, affects gameplay logic).
 * Defines all balance-critical values for Astral Sorcery systems.
 *
 * <p>Registered via {@link ConfigRegistration#register()} during mod construction.
 * Access values via {@code CommonConfig.CONFIG.maxNetworkRange.get()}.</p>
 *
 * <p>Forge config spec creates a TOML file at:
 * {@code config/astralsorcery-common.toml}</p>
 */
public final class CommonConfig {

    public static final CommonConfig CONFIG;
    public static final ForgeConfigSpec SPEC;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        CONFIG = new CommonConfig(builder);
        SPEC = builder.build();
    }

    // ========================================================================
    // Starlight Network
    // ========================================================================

    /** Maximum range (blocks) for starlight transmission links. */
    public final ForgeConfigSpec.IntValue maxNetworkRange;

    /** Multiplier for the starlight output of collector crystals. */
    public final ForgeConfigSpec.DoubleValue baseCollectorOutput;

    /** Whether collector crystals can collect starlight during the day (reduced). */
    public final ForgeConfigSpec.BooleanValue allowDaytimeCollection;

    /** Whether players get a tome when they join for the first time. */
    public final ForgeConfigSpec.BooleanValue giveJournalOnJoin;

    /** Whether beams of colored lenses affect players. */
    public final ForgeConfigSpec.BooleanValue coloredLensesAffectPlayers;

    // ========================================================================
    // Altar Crafting
    // ========================================================================

    /** Craft time multiplier (1.0 = normal, 2.0 = double time). */
    public final ForgeConfigSpec.DoubleValue altarCraftTimeMultiplier;

    public final ForgeConfigSpec.BooleanValue liquidStarlightInteractionAquamarine;
    public final ForgeConfigSpec.BooleanValue liquidStarlightInteractionSand;
    public final ForgeConfigSpec.BooleanValue liquidStarlightInteractionIce;

    // ========================================================================
    // Crystal Properties
    // ========================================================================

    /** Chance per tick for crystal growth (0.0-1.0). */
    public final ForgeConfigSpec.DoubleValue crystalGrowthChance;

    // ========================================================================
    // Perk System
    // ========================================================================

    /** Maximum perk level a player can reach. */
    public final ForgeConfigSpec.IntValue maxPerkLevel;

    // ========================================================================
    // Rituals
    // ========================================================================

    /** Mods whose ores the mod never generates. */
    public final ForgeConfigSpec.ConfigValue<List<? extends String>> modidOreBlacklist;

    /** Block entities that the mod never speeds up. */
    public final ForgeConfigSpec.ConfigValue<List<? extends String>> tileAccelerationBlacklist;

    /** The liquids the evershifting fountain can find below chunks. */
    public final ForgeConfigSpec.ConfigValue<List<? extends String>> fluidRarities;
    public final ForgeConfigSpec.IntValue flareAmbientSpawnChance;
    public final ForgeConfigSpec.BooleanValue flareAttackBats;
    public final ForgeConfigSpec.BooleanValue flareAttackPhantoms;

    // ========================================================================
    // World Generation
    // ========================================================================

    /** Whether to generate ancient shrines in new worlds. */
    public final ForgeConfigSpec.BooleanValue generateShrines;

    // ========================================================================
    // Celestial & Starlight
    // ========================================================================

    /**
     * Length of one Astral Sorcery "day" in ticks. Normally 24000 (standard MC).
     * Change only when using a mod that also changes the actual MC day length.
     */
    public final ForgeConfigSpec.IntValue dayLength;

    /** Day-time starlight collection fraction (0.0 = none, 0.2 = default). */
    public final ForgeConfigSpec.DoubleValue daytimeStarlightFraction;

    /** Weather penalty for starlight (rain, 0.7 = default 30% reduction). */
    public final ForgeConfigSpec.DoubleValue rainStarlightPenalty;

    /** Weather penalty for starlight (thunderstorm, 0.5 = 50% reduction). */
    public final ForgeConfigSpec.DoubleValue thunderStarlightPenalty;

    /** Full moon starlight bonus multiplier. */
    public final ForgeConfigSpec.DoubleValue fullMoonBonus;

    // ========================================================================
    // Mob Spawning
    // ========================================================================

    /** If true, the Lucerna ritual spawn-deny effect blocks all mob types (not just monsters). */
    public final ForgeConfigSpec.BooleanValue mobSpawningDenyAllTypes;

    // ========================================================================
    // Debug Logging
    // ========================================================================

    /** Per-category debug logging toggles. */
    public final Map<LogCategory, ForgeConfigSpec.BooleanValue> debugLogging
            = new EnumMap<>(LogCategory.class);

    // ========================================================================
    // Constructor — builds the config spec
    // ========================================================================

    private CommonConfig(@Nonnull ForgeConfigSpec.Builder builder) {
        builder.push("general");
        giveJournalOnJoin = builder
                .comment("If set to true, players get a journal when they join the server for the first time")
                .define("giveJournalOnJoin", true);
        builder.pop();

        // --- Starlight Network ---
        builder.push("starlight_network");
        maxNetworkRange = builder
                .comment("Maximum range (blocks) for starlight transmission links")
                .defineInRange("maxRange", 16, 4, 64);
        baseCollectorOutput = builder
                .comment("Multiplier for the starlight output of collector crystals")
                .defineInRange("baseCollectorOutput", 1.0, 0.1, 10.0);
        allowDaytimeCollection = builder
                .comment("Whether collector crystals can collect reduced starlight during the day")
                .define("allowDaytimeCollection", true);
        coloredLensesAffectPlayers = builder
                .comment("Set this to false to prevent players from being affected by entity-related colored lens effects")
                .define("coloredLensesAffectPlayers", true);
        builder.pop();

        // --- Altar Crafting ---
        builder.push("altar");
        altarCraftTimeMultiplier = builder
                .comment("Craft time multiplier (1.0 = normal)")
                .defineInRange("craftTimeMultiplier", 1.0, 0.1, 10.0);
        builder.pop();

        // --- Crystal Properties ---
        builder.push("crystal");
        crystalGrowthChance = builder
                .comment("Chance per tick for a crystal to grow (starlight permitting)")
                .defineInRange("growthChance", 0.01, 0.001, 1.0);
        builder.pop();

        // --- Perk System ---
        builder.push("perks");
        maxPerkLevel = builder
                .comment("Maximum level a player can reach in the perk system")
                .defineInRange("maxLevel", 40, 10, 100);
        RegistryPerks.initConfig(entry -> entry.accept(builder));
        builder.pop();

        BlockEntityTreeBeacon.CONFIG.accept(builder);

        fluidRarities = builder
                .comment("Liquids the evershifting fountain's neromantic prime can find below chunks. "
                        + "The lower the rarity is compared to the others, the more rare the liquid. "
                        + "Format: <FluidName>;<guaranteedMbAmount>;<additionalRandomMbAmount>;<rarity>")
                .defineListAllowEmpty(List.of("fluidRarities"), () -> FluidRarityRegistry.DEFAULTS,
                        entry -> entry instanceof String);

        // --- Flares ---
        builder.push("flares");
        flareAmbientSpawnChance = builder
                .comment("How rare flares are that appear where starlight is used: the lower, the more common. "
                        + "0 = never")
                .defineInRange("flareAmbientSpawnChance", 10, 0, 200_000);
        flareAttackBats = builder
                .comment("Whether flares occasionally kill bats close to them")
                .define("flareAttackBats", true);
        flareAttackPhantoms = builder
                .comment("Whether flares occasionally kill phantoms close to them")
                .define("flareAttackPhantoms", true);
        builder.pop();

        // --- Rituals ---
        builder.push("rituals");
        modidOreBlacklist = builder
                .comment("Mods whose ores are never created at random by this mod")
                .defineListAllowEmpty(List.of("modidOreBlacklist"), () -> List.of("techreborn", "gregtech"),
                        entry -> entry instanceof String);
        tileAccelerationBlacklist = builder
                .comment("Block entities that are never sped up: what their id or the name of their class "
                        + "starts with, or the full name of a class they inherit from")
                .defineListAllowEmpty(List.of("tileAccelerationBlacklist"),
                        () -> TileAcceleration.DEFAULT_BLACKLIST,
                        entry -> entry instanceof String filter && !filter.isEmpty());
        ConstellationEffectRegistry.createConfigEntries(builder);
        builder.pop();

        builder.push("crafting");
        liquidStarlightInteractionAquamarine = builder
                .comment("Set this to false to disable that liquid starlight + lava occasionally/rarely produces aquamarine shale instead of sand")
                .define("liquidStarlightInteractionAquamarine", true);
        liquidStarlightInteractionSand = builder
                .comment("Set this to false to disable that liquid starlight + lava produces sand")
                .define("liquidStarlightInteractionSand", true);
        liquidStarlightInteractionIce = builder
                .comment("Set this to false to disable that liquid starlight + water produces ice")
                .define("liquidStarlightInteractionIce", true);
        builder.pop();

        // --- World Generation ---
        builder.push("worldgen");
        generateShrines = builder
                .comment("Whether to generate ancient shrines in new worlds")
                .define("generateShrines", true);
        builder.pop();

        // --- Celestial & Starlight ---
        builder.push("celestial");
        dayLength = builder
                .comment("Length of one Astral Sorcery day in ticks. Set this to match any mod that changes the actual MC day length (default 24000).")
                .defineInRange("dayLength", 24000, 1000, 400_000);
        daytimeStarlightFraction = builder
                .comment("Fraction of starlight available during daytime (0 = none)")
                .defineInRange("daytimeFraction", 0.2, 0.0, 1.0);
        rainStarlightPenalty = builder
                .comment("Starlight multiplier during rain (1.0 = no penalty)")
                .defineInRange("rainPenalty", 0.7, 0.0, 1.0);
        thunderStarlightPenalty = builder
                .comment("Starlight multiplier during thunderstorms")
                .defineInRange("thunderPenalty", 0.5, 0.0, 1.0);
        fullMoonBonus = builder
                .comment("Starlight multiplier during full moon")
                .defineInRange("fullMoonBonus", 1.2, 1.0, 3.0);
        builder.pop();

        // --- Mob Spawning ---
        builder.push("mob_spawning");
        mobSpawningDenyAllTypes = builder
                .comment("If true, the Lucerna spawn-deny ritual blocks all mob types instead of only monsters")
                .define("denyAllTypes", false);
        builder.pop();

        // --- Debug Logging ---
        builder.push("debug");
        for (LogCategory category : LogCategory.values()) {
            debugLogging.put(category, builder
                    .comment("Enable debug logging for the " + category.name() + " category")
                    .define("log" + toTitleCase(category.name()), false));
        }
        builder.pop();
    }

    private static String toTitleCase(@Nonnull String upper) {
        if (upper.isEmpty()) return upper;
        String lower = upper.toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : lower.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return sb.toString();
    }
}
