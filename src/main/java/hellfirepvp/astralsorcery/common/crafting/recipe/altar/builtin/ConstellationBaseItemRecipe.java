package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Writes a constellation given by the recipe onto the result.
 */
public class ConstellationBaseItemRecipe extends SimpleAltarRecipe {

    private static final String KEY_CONSTELLATION = "constellation";

    @Nullable
    private ResourceLocation constellation = null;

    public ConstellationBaseItemRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Override
    @Nonnull
    public ItemStack getOutputForRender(@Nonnull Iterable<ItemStack> inventoryContents) {
        ItemStack out = super.getOutputForRender(inventoryContents);
        setConstellation(out);
        return out;
    }

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> out = super.getOutputs(altar);
        out.forEach(this::setConstellation);
        return out;
    }

    private void setConstellation(@Nonnull ItemStack out) {
        if (constellation != null && out.getItem() instanceof ItemConstellationPaper) {
            ItemConstellationPaper.setConstellation(out, constellation);
        }
    }

    @Override
    public void deserializeAdditionalJson(@Nonnull JsonObject options) {
        super.deserializeAdditionalJson(options);
        if (options.has(KEY_CONSTELLATION)) {
            constellation = new ResourceLocation(GsonHelper.getAsString(options, KEY_CONSTELLATION));
        }
    }

    @Override
    public void writeRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.writeRecipeSync(buf);
        buf.writeNullable(constellation, FriendlyByteBuf::writeResourceLocation);
    }

    @Override
    public void readRecipeSync(@Nonnull FriendlyByteBuf buf) {
        super.readRecipeSync(buf);
        constellation = buf.readNullable(FriendlyByteBuf::readResourceLocation);
    }
}
