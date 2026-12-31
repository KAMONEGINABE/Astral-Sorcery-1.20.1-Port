package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;

import javax.annotation.Nonnull;

/**
 * Turns the altar into the constellation altar instead of dropping a result.
 */
public class ConstellationUpgradeRecipe extends AltarUpgradeRecipe {

    public ConstellationUpgradeRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    protected BlockAltar.AltarType getUpgradedType() {
        return BlockAltar.AltarType.CONSTELLATION;
    }
}
