package hellfirepvp.astralsorcery.common.item.crystal;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.world.item.Rarity;

import javax.annotation.Nonnull;
import java.awt.Color;

/** A crystal grown in a cluster, which can have more attributes than a rock crystal. */
public class ItemCelestialCrystal extends ItemCrystalBase {

    public ItemCelestialCrystal() {
        super(defaultProperties().rarity(Rarity.RARE));
    }

    @Nonnull
    @Override
    protected Color getItemEntityColor() {
        return ColorsAS.CELESTIAL_CRYSTAL;
    }

    @Override
    public int getGeneratedPropertyTiers() {
        return 8;
    }

    @Override
    public int getMaxPropertyTiers() {
        return 10;
    }

    @Nonnull
    @Override
    public ItemAttunedCrystalBase getTunedItemVariant() {
        return ItemsAS.ATTUNED_CELESTIAL_CRYSTAL.get();
    }

    @Nonnull
    @Override
    public ItemCrystalBase getInertDuplicateItem() {
        return ItemsAS.CELESTIAL_CRYSTAL.get();
    }
}
