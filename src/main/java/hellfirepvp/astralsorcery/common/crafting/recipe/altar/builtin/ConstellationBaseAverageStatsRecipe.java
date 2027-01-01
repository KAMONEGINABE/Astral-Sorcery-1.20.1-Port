package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Gives the result the average of the attributes of all used crystals.
 */
public class ConstellationBaseAverageStatsRecipe extends ConstellationBaseItemRecipe {

    public ConstellationBaseAverageStatsRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    public ItemStack getOutputForRender(@Nonnull Iterable<ItemStack> inventoryContents) {
        ItemStack out = super.getOutputForRender(inventoryContents);
        setStats(out, inventoryContents);
        return out;
    }

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> out = super.getOutputs(altar);
        out.forEach(stack -> setStats(stack, altar.getInventory()));
        return out;
    }

    private static void setStats(@Nonnull ItemStack out, @Nonnull Iterable<ItemStack> inventoryContents) {
        if (!(out.getItem() instanceof CrystalAttributeItem item)) return;
        CrystalAttributes.Builder builder = CrystalAttributes.Builder.newBuilder(true);
        int count = 0;
        for (ItemStack stack : inventoryContents) {
            CrystalAttributes attributes = CrystalAttributes.getCrystalAttributes(stack);
            if (attributes != null) {
                builder.addAll(attributes);
                count++;
            }
        }
        if (count > 0) {
            item.setAttributes(out, builder.buildAverage(count));
        }
    }
}
