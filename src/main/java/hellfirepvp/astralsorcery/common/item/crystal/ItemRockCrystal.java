package hellfirepvp.astralsorcery.common.item.crystal;

import hellfirepvp.astralsorcery.common.lib.ItemsAS;

import javax.annotation.Nonnull;

/** The crystal found deep underground. */
public class ItemRockCrystal extends ItemCrystalBase {

    public ItemRockCrystal() {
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
