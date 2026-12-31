package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;

import javax.annotation.Nonnull;

/**
 * Turns the altar into the radiance altar instead of dropping a result.
 */
public class TraitUpgradeRecipe extends AltarUpgradeRecipe {

    public TraitUpgradeRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    protected BlockAltar.AltarType getUpgradedType() {
        return BlockAltar.AltarType.RADIANCE;
    }
}
