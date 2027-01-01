package hellfirepvp.astralsorcery.common.item.crystal;

import hellfirepvp.astralsorcery.common.lib.ItemsAS;

import javax.annotation.Nonnull;

/** A rock crystal from the attunement altar. */
public class ItemAttunedRockCrystal extends ItemAttunedCrystalBase {

    public ItemAttunedRockCrystal() {
        super(defaultProperties());
    }

    @Nonnull
    @Override
    public ItemAttunedCrystalBase getTunedItemVariant() {
        return ItemsAS.ATTUNED_ROCK_CRYSTAL.get();
    }

    @Nonnull
    @Override
    public ItemCrystalBase getInertDuplicateItem() {
        return ItemsAS.ROCK_CRYSTAL.get();
    }
}
