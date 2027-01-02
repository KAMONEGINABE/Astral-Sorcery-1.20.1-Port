package hellfirepvp.astralsorcery.common.lib;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalProperty;
import hellfirepvp.astralsorcery.common.crystal.CrystalPropertyRegistry;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.item.ItemResonator;
import hellfirepvp.astralsorcery.common.item.block.ItemBlockCollectorCrystal;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedCrystalBase;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nonnull;

/**
 * Creative mode tab registration for Astral Sorcery.
 * Tab 1 ("Astral Sorcery"): tools, wands, crystals, constellation items, perk gear, mantles, lenses.
 * Tab 2 ("Astral Sorcery: Blocks"): altars, network blocks, building blocks, ores.
 */
public class CreativeTabsAS {

    private CreativeTabsAS() {}

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AstralSorcery.MODID);

    public static final RegistryObject<CreativeModeTab> ASTRAL_SORCERY_TAB =
            CREATIVE_TABS.register("astralsorcery", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralsorcery"))
                    .icon(CreativeTabsAS::getItemsTabIcon)
                    .displayItems(CreativeTabsAS::populateItemsTab)
                    .build());

    public static final RegistryObject<CreativeModeTab> ASTRAL_SORCERY_BLOCKS_TAB =
            CREATIVE_TABS.register("astralsorcery_blocks", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralsorcery.blocks"))
                    .icon(CreativeTabsAS::getBlocksTabIcon)
                    .displayItems(CreativeTabsAS::populateBlocksTab)
                    .build());

    // -------------------------------------------------------------------------
    // Tab 1: Items — tools, crystals, papers, perks, armor, lenses
    // -------------------------------------------------------------------------

    @Nonnull
    private static ItemStack getItemsTabIcon() {
        return new ItemStack(ItemsAS.WAND.get());
    }

    private static void populateItemsTab(@Nonnull CreativeModeTab.ItemDisplayParameters parameters,
                                         @Nonnull CreativeModeTab.Output output) {
        // === Tools & Wands ===
        output.accept(ItemsAS.WAND.get());
        output.accept(ItemsAS.ARCHITECT_WAND.get());
        output.accept(ItemsAS.BLINK_WAND.get());
        output.accept(ItemsAS.EXCHANGE_WAND.get());
        output.accept(ItemsAS.GRAPPLE_WAND.get());
        output.accept(ItemsAS.ILLUMINATION_WAND.get());
        output.accept(ItemsAS.LINKING_TOOL.get());
        output.accept(ItemsAS.HAND_TELESCOPE.get());
        output.accept(ItemsAS.CHISEL.get());
        output.accept(ItemsAS.RESONATOR.get());
        ItemStack upgradedResonator = new ItemStack(ItemsAS.RESONATOR.get());
        ItemResonator.applyUpgrade(upgradedResonator, ItemResonator.ResonatorUpgrade.FLUID_FIELDS);
        ItemResonator.applyUpgrade(upgradedResonator, ItemResonator.ResonatorUpgrade.AREA_SIZE);
        output.accept(upgradedResonator);
        output.accept(ItemsAS.TOME.get());
        output.accept(ItemsAS.PARCHMENT.get());
        output.accept(ItemsAS.ENCHANTMENT_AMULET.get());
        output.accept(ItemsAS.KNOWLEDGE_SHARE.get());
        output.accept(ItemsAS.KNOWLEDGE_SHARE.get().createCreative());

        // === Crystal Tools — with the best attributes ===
        output.accept(withAttributes(ItemsAS.CRYSTAL_PICKAXE.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.CRYSTAL_AXE.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.CRYSTAL_SHOVEL.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.CRYSTAL_SWORD.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.INFUSED_CRYSTAL_PICKAXE.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.INFUSED_CRYSTAL_AXE.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.INFUSED_CRYSTAL_SHOVEL.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.INFUSED_CRYSTAL_SWORD.get(),
                CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES));

        // === Crystals & Materials ===
        // These get random attributes in the inventory
        output.accept(ItemsAS.ROCK_CRYSTAL.get());
        addAttunedCrystals(output, ItemsAS.ATTUNED_ROCK_CRYSTAL.get());
        output.accept(ItemsAS.CELESTIAL_CRYSTAL.get());
        addAttunedCrystals(output, ItemsAS.ATTUNED_CELESTIAL_CRYSTAL.get());
        output.accept(ItemsAS.AQUAMARINE.get());
        output.accept(ItemsAS.STARDUST.get());
        output.accept(ItemsAS.STARMETAL_INGOT.get());
        output.accept(ItemsAS.STARMETAL_DUST.get());
        output.accept(ItemsAS.RESONATING_GEM.get());
        output.accept(ItemsAS.GLASS_LENS.get());
        output.accept(ItemsAS.INFUSED_GLASS.get());
        output.accept(ItemsAS.ILLUMINATION_POWDER.get());
        output.accept(ItemsAS.NOCTURNAL_POWDER.get());
        output.accept(ItemsAS.FORMATION_STONE.get());
        output.accept(ItemsAS.BUCKET_LIQUID_STARLIGHT.get());

        // === Constellation Items ===
        output.accept(ItemsAS.CONSTELLATION_PAPER.get()); // blank
        for (IConstellation cst : ConstellationRegistry.getAllConstellations()) {
            ItemStack paper = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
            ItemConstellationPaper.setConstellation(paper, cst.getRegistryName());
            output.accept(paper);
        }
        output.accept(ItemsAS.KNOWLEDGE_FRAGMENT.get());

        // === Perk Items ===
        output.accept(ItemsAS.DAZZLING_GEM.get());
        output.accept(ItemsAS.DAZZLING_FRAME.get());
        output.accept(ItemsAS.PERK_GEM_DAY.get());
        output.accept(ItemsAS.PERK_GEM_NIGHT.get());
        output.accept(ItemsAS.PERK_GEM_SKY.get());
        output.accept(ItemsAS.PERK_SEAL.get());

        // === Shifting Stars ===
        output.accept(ItemsAS.SHIFTING_STAR.get());
        output.accept(ItemsAS.SHIFTING_STAR_AEVITAS.get());
        output.accept(ItemsAS.SHIFTING_STAR_ARMARA.get());
        output.accept(ItemsAS.SHIFTING_STAR_DISCIDIA.get());
        output.accept(ItemsAS.SHIFTING_STAR_EVORSIO.get());
        output.accept(ItemsAS.SHIFTING_STAR_VICIO.get());

        // === Mantles (Armor) ===
        output.accept(ItemsAS.MANTLE.get());
        output.accept(ItemsAS.MANTLE_DISCIDIA.get());
        output.accept(ItemsAS.MANTLE_ARMARA.get());
        output.accept(ItemsAS.MANTLE_VICIO.get());
        output.accept(ItemsAS.MANTLE_AEVITAS.get());
        output.accept(ItemsAS.MANTLE_EVORSIO.get());
        output.accept(ItemsAS.MANTLE_BOOTES.get());
        output.accept(ItemsAS.MANTLE_FORNAX.get());
        output.accept(ItemsAS.MANTLE_HOROLOGIUM.get());
        output.accept(ItemsAS.MANTLE_LUCERNA.get());
        output.accept(ItemsAS.MANTLE_MINERALIS.get());
        output.accept(ItemsAS.MANTLE_OCTANS.get());
        output.accept(ItemsAS.MANTLE_PELOTRIO.get());

        // === Colored Lenses ===
        output.accept(ItemsAS.COLORED_LENS_FIRE.get());
        output.accept(ItemsAS.COLORED_LENS_BREAK.get());
        output.accept(ItemsAS.COLORED_LENS_GROWTH.get());
        output.accept(ItemsAS.COLORED_LENS_DAMAGE.get());
        output.accept(ItemsAS.COLORED_LENS_REGENERATION.get());
        output.accept(ItemsAS.COLORED_LENS_PUSH.get());
        output.accept(ItemsAS.COLORED_LENS_SPECTRAL.get());
    }

    // -------------------------------------------------------------------------
    // Tab 2: Blocks — altars, network, building blocks, ores
    // -------------------------------------------------------------------------

    @Nonnull
    private static ItemStack getBlocksTabIcon() {
        return new ItemStack(ItemsAS.ALTAR_DISCOVERY_ITEM.get());
    }

    private static void populateBlocksTab(@Nonnull CreativeModeTab.ItemDisplayParameters parameters,
                                          @Nonnull CreativeModeTab.Output output) {
        // === Functional Blocks ===
        output.accept(ItemsAS.ALTAR_DISCOVERY_ITEM.get());
        output.accept(ItemsAS.ALTAR_ATTUNEMENT_ITEM.get());
        output.accept(ItemsAS.ALTAR_CONSTELLATION_ITEM.get());
        output.accept(ItemsAS.ALTAR_RADIANCE_ITEM.get());
        output.accept(ItemsAS.ATTUNEMENT_ALTAR_ITEM.get());
        output.accept(ItemsAS.INFUSER_ITEM.get());
        output.accept(ItemsAS.WELL_ITEM.get());
        output.accept(ItemsAS.RITUAL_PEDESTAL_ITEM.get());
        output.accept(ItemsAS.CHALICE_ITEM.get());
        output.accept(ItemsAS.FOUNTAIN_ITEM.get());
        output.accept(ItemsAS.FOUNTAIN_PRIME_LIQUID_ITEM.get());
        output.accept(ItemsAS.FOUNTAIN_PRIME_ORE_ITEM.get());
        output.accept(ItemsAS.FOUNTAIN_PRIME_VORTEX_ITEM.get());
        output.accept(ItemsAS.GATEWAY_ITEM.get());
        output.accept(ItemsAS.TELESCOPE_ITEM.get());
        output.accept(ItemsAS.OBSERVATORY_ITEM.get());
        output.accept(ItemsAS.TREE_BEACON_ITEM.get());
        output.accept(ItemsAS.REFRACTION_TABLE_ITEM.get());
        output.accept(ItemsAS.RITUAL_LINK_ITEM.get());

        // === Starlight Network — one collector crystal per constellation ===
        addCollectorCrystals(output, ItemsAS.COLLECTOR_CRYSTAL_ITEM.get());
        addCollectorCrystals(output, ItemsAS.CELESTIAL_COLLECTOR_CRYSTAL_ITEM.get());
        output.accept(withAttributes(ItemsAS.LENS_ITEM.get(), CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES));
        output.accept(withAttributes(ItemsAS.PRISM_ITEM.get(), CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES));
        output.accept(ItemsAS.SPECTRAL_RELAY_ITEM.get());

        // === Crystal Clusters ===
        ItemsAS.CELESTIAL_CRYSTAL_CLUSTER_ITEM.get().createStages().forEach(output::accept);
        ItemsAS.GEM_CRYSTAL_CLUSTER_ITEM.get().createStages().forEach(output::accept);

        // === Building Blocks: Marble ===
        output.accept(ItemsAS.MARBLE_RAW_ITEM.get());
        output.accept(ItemsAS.MARBLE_BRICKS_ITEM.get());
        output.accept(ItemsAS.MARBLE_ARCH_ITEM.get());
        output.accept(ItemsAS.MARBLE_CHISELED_ITEM.get());
        output.accept(ItemsAS.MARBLE_ENGRAVED_ITEM.get());
        output.accept(ItemsAS.MARBLE_RUNED_ITEM.get());
        output.accept(ItemsAS.MARBLE_PILLAR_ITEM.get());
        output.accept(ItemsAS.MARBLE_SLAB_ITEM.get());
        output.accept(ItemsAS.MARBLE_STAIRS_ITEM.get());

        // === Building Blocks: Black Marble ===
        output.accept(ItemsAS.BLACK_MARBLE_RAW_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_ARCH_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_BRICKS_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_CHISELED_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_ENGRAVED_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_RUNED_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_PILLAR_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_SLAB_ITEM.get());
        output.accept(ItemsAS.BLACK_MARBLE_STAIRS_ITEM.get());

        // === Building Blocks: Infused Wood ===
        output.accept(ItemsAS.INFUSED_WOOD_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_PLANKS_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_ARCH_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_COLUMN_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_ENGRAVED_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_ENRICHED_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_INFUSED_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_SLAB_ITEM.get());
        output.accept(ItemsAS.INFUSED_WOOD_STAIRS_ITEM.get());

        // === Ores & Ore Blocks ===
        output.accept(ItemsAS.ROCK_CRYSTAL_ORE_ITEM.get());
        output.accept(ItemsAS.AQUAMARINE_ORE_ITEM.get());
        output.accept(ItemsAS.STARMETAL_ORE_ITEM.get());
        output.accept(ItemsAS.STARMETAL_ITEM.get());
        output.accept(ItemsAS.GLOW_FLOWER_ITEM.get());
        output.accept(ItemsAS.ILLUMINATOR_ITEM.get());
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void addAttunedCrystals(@Nonnull CreativeModeTab.Output output,
                                           @Nonnull ItemAttunedCrystalBase item) {
        for (IWeakConstellation constellation : ConstellationRegistry.getWeakConstellations()) {
            ItemStack stack = new ItemStack(item);
            item.setAttunedConstellation(stack, constellation);
            output.accept(stack);
        }
    }

    private static void addCollectorCrystals(@Nonnull CreativeModeTab.Output output,
                                             @Nonnull ItemBlockCollectorCrystal item) {
        for (IWeakConstellation constellation : ConstellationRegistry.getWeakConstellations()) {
            CrystalAttributes attributes = CrystalPropertiesAS.CREATIVE_COLLECTOR_ATTRIBUTES;
            CrystalProperty focus = CrystalPropertyRegistry.INSTANCE.getConstellationProperty(constellation);
            if (focus != null) {
                attributes = attributes.modifyLevel(focus, focus.getMaxTier());
            }
            ItemStack stack = withAttributes(item, attributes);
            item.setAttunedConstellation(stack, constellation);
            output.accept(stack);
        }
    }

    @Nonnull
    private static ItemStack withAttributes(@Nonnull Item item, @Nonnull CrystalAttributes attributes) {
        ItemStack stack = new ItemStack(item);
        attributes.store(stack);
        return stack;
    }
}
