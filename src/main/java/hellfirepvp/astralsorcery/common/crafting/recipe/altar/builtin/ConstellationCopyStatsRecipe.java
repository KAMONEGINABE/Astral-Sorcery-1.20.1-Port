package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import com.google.common.collect.Iterables;
import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Copies the constellations of a used crystal onto the result, next to the averaged attributes.
 */
public class ConstellationCopyStatsRecipe extends ConstellationBaseAverageStatsRecipe {

    private int constellationSlot = -1;

    public ConstellationCopyStatsRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    public ItemStack getOutputForRender(@Nonnull Iterable<ItemStack> inventoryContents) {
        ItemStack out = super.getOutputForRender(inventoryContents);
        copyConstellation(out, inventoryContents);
        return out;
    }

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> out = super.getOutputs(altar);
        out.forEach(stack -> copyConstellation(stack, altar.getInventory()));
        return out;
    }

    private void copyConstellation(@Nonnull ItemStack out, @Nonnull Iterable<ItemStack> inventoryContents) {
        if (!(out.getItem() instanceof ConstellationItem target)) {
            return;
        }
        Iterable<ItemStack> sources = inventoryContents;
        if (constellationSlot >= 0) {
            ItemStack preferred = Iterables.get(inventoryContents, constellationSlot, ItemStack.EMPTY);
            sources = Iterables.concat(List.of(preferred), inventoryContents);
        }
        for (ItemStack stack : sources) {
            if (stack.getItem() instanceof ConstellationItem source) {
                if (target.getAttunedConstellation(out) == null) {
                    target.setAttunedConstellation(out, source.getAttunedConstellation(stack));
                }
                if (target.getTraitConstellation(out) == null) {
                    target.setTraitConstellation(out, source.getTraitConstellation(stack));
                }
            }
        }
    }

    @Override
    public void deserializeAdditionalJson(@Nonnull JsonObject options) {
        super.deserializeAdditionalJson(options);
        constellationSlot = GsonHelper.getAsInt(options, "constellationSlot", -1);
    }

    @Override
    public void writeRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.writeRecipeSync(buf);
        buf.writeVarInt(constellationSlot);
    }

    @Override
    public void readRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.readRecipeSync(buf);
        constellationSlot = buf.readVarInt();
    }
}
