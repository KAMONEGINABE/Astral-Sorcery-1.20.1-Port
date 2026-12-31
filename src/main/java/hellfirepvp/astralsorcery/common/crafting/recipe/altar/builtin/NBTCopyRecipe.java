package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Copies the data of matching ingredients, such as enchantments, onto the result.
 */
public class NBTCopyRecipe extends SimpleAltarRecipe {

    private final List<Ingredient> searchIngredients = new ArrayList<>();

    public NBTCopyRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> outputs = super.getOutputs(altar);
        for (ItemStack existing : altar.getInventory()) {
            if (existing.getTag() == null || searchIngredients.stream().noneMatch(match -> match.test(existing))) {
                continue;
            }
            for (ItemStack output : outputs) {
                NBTHelper.deepMerge(output.getOrCreateTag(), existing.getTag().copy(), true);
            }
        }
        return outputs;
    }

    @Override
    public void deserializeAdditionalJson(@Nonnull JsonObject options) {
        super.deserializeAdditionalJson(options);
        for (JsonElement element : GsonHelper.getAsJsonArray(options, "copy_nbt_from_items_matching", new JsonArray())) {
            searchIngredients.add(Ingredient.fromJson(element));
        }
    }

    @Override
    public void writeRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.writeRecipeSync(buf);
        buf.writeCollection(searchIngredients, (b, ingredient) -> ingredient.toNetwork(b));
    }

    @Override
    public void readRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.readRecipeSync(buf);
        searchIngredients.addAll(buf.readList(Ingredient::fromNetwork));
    }
}
