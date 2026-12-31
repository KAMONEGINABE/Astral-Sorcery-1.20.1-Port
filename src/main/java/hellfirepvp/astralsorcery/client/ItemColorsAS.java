package hellfirepvp.astralsorcery.client;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.item.ItemEnchantmentAmulet;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.item.block.ItemBlockCollectorCrystal;
import hellfirepvp.astralsorcery.common.item.lens.ItemColoredLens;
import hellfirepvp.astralsorcery.common.item.wand.ItemIlluminationWand;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/**
 * Item tints. Matches the {@code ItemDynamicColor} implementations of 1.16.5.
 */
final class ItemColorsAS {

    private static final int NO_TINT = -1;
    private static final int OPAQUE = 0xFF000000;
    private static final int UNKNOWN_CONSTELLATION = 0xFF595959;
    /** Ticks an amulet without a fixed color takes to cycle through all hues. */
    private static final long AMULET_HUE_CYCLE = 500_000L;

    private ItemColorsAS() {}

    static void register(@Nonnull RegisterColorHandlersEvent.Item event) {
        event.register(ItemColorsAS::collectorCrystal,
                BlocksAS.COLLECTOR_CRYSTAL.get(), BlocksAS.CELESTIAL_COLLECTOR_CRYSTAL.get());
        event.register(ItemColorsAS::coloredLens, itemsOfType(ItemColoredLens.class));
        event.register(ItemColorsAS::mantle, itemsOfType(ItemMantle.class));
        event.register(ItemColorsAS::constellationPaper, ItemsAS.CONSTELLATION_PAPER.get());
        event.register(ItemColorsAS::illuminationWand, ItemsAS.ILLUMINATION_WAND.get());
        event.register(ItemColorsAS::enchantmentAmulet, ItemsAS.ENCHANTMENT_AMULET.get());
    }

    @Nonnull
    private static ItemLike[] itemsOfType(@Nonnull Class<? extends Item> type) {
        return ItemsAS.ITEMS.getEntries().stream()
                .map(RegistryObject::get)
                .filter(type::isInstance)
                .toArray(ItemLike[]::new);
    }

    private static int collectorCrystal(@Nonnull ItemStack stack, int tintIndex) {
        if (tintIndex != 0 || !(stack.getItem() instanceof ItemBlockCollectorCrystal item)) return NO_TINT;
        IWeakConstellation cst = item.getAttunedConstellation(stack);
        return cst != null ? cst.getConstellationColor().getRGB() : NO_TINT;
    }

    private static int coloredLens(@Nonnull ItemStack stack, int tintIndex) {
        return stack.getItem() instanceof ItemColoredLens lens
                ? lens.getLensColor().getBeamColor().getRGB() : NO_TINT;
    }

    private static int mantle(@Nonnull ItemStack stack, int tintIndex) {
        if (tintIndex != 1 || !(stack.getItem() instanceof ItemMantle mantle)) return NO_TINT;
        ResourceLocation key = mantle.getConstellation();
        IConstellation cst = key == null ? null : ConstellationRegistry.getConstellation(key);
        return cst != null ? OPAQUE | cst.getConstellationColor().getRGB() : OPAQUE;
    }

    /** Only constellations the player has discovered show their color. */
    private static int constellationPaper(@Nonnull ItemStack stack, int tintIndex) {
        if (tintIndex != 1) return NO_TINT;
        IConstellation cst = getPaperConstellation(stack);
        if (cst != null && ResearchHelper.getClientProgress().hasDiscovered(cst.getRegistryName())) {
            return OPAQUE | cst.getConstellationColor().getRGB();
        }
        return UNKNOWN_CONSTELLATION;
    }

    @Nullable
    private static IConstellation getPaperConstellation(@Nonnull ItemStack stack) {
        ResourceLocation key = ItemConstellationPaper.getConstellation(stack);
        return key != null ? ConstellationRegistry.getConstellation(key) : null;
    }

    private static int illuminationWand(@Nonnull ItemStack stack, int tintIndex) {
        if (tintIndex != 1) return NO_TINT;
        return OPAQUE | ColorUtils.flareColorFromDye(ItemIlluminationWand.getConfiguredColor(stack)).getRGB();
    }

    private static int enchantmentAmulet(@Nonnull ItemStack stack, int tintIndex) {
        if (tintIndex != 1) return NO_TINT;
        return ItemEnchantmentAmulet.getAmuletColor(stack).orElseGet(() -> {
            float hue = (ClientScheduler.getClientTick() % AMULET_HUE_CYCLE) / (float) AMULET_HUE_CYCLE;
            return Color.getHSBColor(hue, 0.7F, 1.0F).getRGB();
        });
    }
}
