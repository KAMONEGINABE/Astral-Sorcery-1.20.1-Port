package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalCalculations;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Yields more of the result the larger the used crystal is.
 */
public class CrystalCountRecipe extends ConstellationBaseAverageStatsRecipe {

    public CrystalCountRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    public ItemStack getOutputForRender(@Nonnull Iterable<ItemStack> inventoryContents) {
        ItemStack out = super.getOutputForRender(inventoryContents);
        setAmount(out);
        return out;
    }

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> out = super.getOutputs(altar);
        out.forEach(CrystalCountRecipe::setAmount);
        return out;
    }

    private static void setAmount(@Nonnull ItemStack out) {
        CrystalAttributes attributes = CrystalAttributes.getCrystalAttributes(out);
        if (attributes != null && !attributes.isEmpty()) {
            out.setCount(CrystalCalculations.getSizeCraftingAmount(attributes));
        }
    }
}
