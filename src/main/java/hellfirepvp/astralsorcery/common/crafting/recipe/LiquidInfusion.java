package hellfirepvp.astralsorcery.common.crafting.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.lib.RecipeSerializersAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.crafting.helper.RecipeHelper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Infuses the item on an infuser with the liquid in the pools around it.
 */
public class LiquidInfusion implements Recipe<Container>, GatedRecipe.Progression {

    @Nonnull
    private final ResourceLocation id;
    private final int duration;
    @Nonnull
    private final Fluid liquidInput;
    @Nonnull
    private final Ingredient itemInput;
    @Nonnull
    private final ItemStack output;
    private final float consumptionChance;
    private final boolean consumeMultipleFluids;
    private final boolean acceptChaliceInput;
    private final boolean copyNBTToOutputs;

    public LiquidInfusion(@Nonnull ResourceLocation id, int duration, @Nonnull Fluid liquidInput,
                          @Nonnull Ingredient itemInput, @Nonnull ItemStack output, float consumptionChance,
                          boolean consumeMultipleFluids, boolean acceptChaliceInput, boolean copyNBTToOutputs) {
        this.id = id;
        this.duration = duration;
        this.liquidInput = liquidInput;
        this.itemInput = itemInput;
        this.output = output;
        this.consumptionChance = Mth.clamp(consumptionChance, 0F, 1F);
        this.consumeMultipleFluids = consumeMultipleFluids;
        this.acceptChaliceInput = acceptChaliceInput;
        this.copyNBTToOutputs = copyNBTToOutputs;
    }

    public int getDuration() {
        return duration;
    }

    @Nonnull
    public Fluid getLiquidInput() {
        return liquidInput;
    }

    @Nonnull
    public Ingredient getItemInput() {
        return itemInput;
    }

    @Nonnull
    public ItemStack getOutput() {
        return output.copy();
    }

    /** The chance that a pool is used up by a craft. */
    public float getConsumptionChance() {
        return consumptionChance;
    }

    /** Whether each of the pools can be used up, instead of just one of them. */
    public boolean doesConsumeMultipleFluids() {
        return consumeMultipleFluids;
    }

    /** Whether nearby chalices can supply the liquid in place of the pools. */
    public boolean acceptsChaliceInput() {
        return acceptChaliceInput;
    }

    public boolean doesCopyNBTToOutputs() {
        return copyNBTToOutputs;
    }

    @Nonnull
    @Override
    public ProgressionTier getRequiredProgression() {
        return ProgressionTier.CONSTELLATION_CRAFT;
    }

    public boolean matches(@Nonnull BlockEntityInfuser infuser, @Nullable Player crafter) {
        return crafter != null && hasProgressionServer(crafter)
                && itemInput.test(infuser.getItemInput())
                && infuser.hasLiquidInPools(liquidInput);
    }

    @Override
    public boolean matches(@Nonnull Container inv, @Nonnull Level level) {
        return itemInput.test(inv.getItem(0));
    }

    @Nonnull
    @Override
    public ItemStack assemble(@Nonnull Container inv, @Nonnull RegistryAccess access) {
        return output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Nonnull
    @Override
    public ItemStack getResultItem(@Nonnull RegistryAccess access) {
        return output.copy();
    }

    @Nonnull
    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializersAS.LIQUID_INFUSION.get();
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {
        return RecipeTypesAS.LIQUID_INFUSION.get();
    }

    /** Reads and syncs the recipes. */
    public static class Serializer implements RecipeSerializer<LiquidInfusion> {

        @Nonnull
        @Override
        public LiquidInfusion fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            Fluid liquid = RecipeHelper.readFluid(json, "fluidInput");
            Ingredient input = Ingredient.fromJson(json.get("input"));
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            float chance = GsonHelper.getAsFloat(json, "consumptionChance");
            int duration = GsonHelper.getAsInt(json, "duration");
            if (duration <= 0) {
                throw new JsonSyntaxException("Duration must be positive: " + duration);
            }
            return new LiquidInfusion(id, duration, liquid, input, output, chance,
                    GsonHelper.getAsBoolean(json, "consumeMultipleFluids", false),
                    GsonHelper.getAsBoolean(json, "acceptChaliceInput", true),
                    GsonHelper.getAsBoolean(json, "copyNBTToOutputs", false));
        }

        @Nullable
        @Override
        public LiquidInfusion fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            int duration = buf.readVarInt();
            Fluid liquid = buf.readRegistryIdSafe(Fluid.class);
            Ingredient input = Ingredient.fromNetwork(buf);
            ItemStack output = buf.readItem();
            return new LiquidInfusion(id, duration, liquid, input, output, buf.readFloat(),
                    buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull LiquidInfusion recipe) {
            buf.writeVarInt(recipe.duration);
            buf.writeRegistryId(ForgeRegistries.FLUIDS, recipe.liquidInput);
            recipe.itemInput.toNetwork(buf);
            buf.writeItem(recipe.output);
            buf.writeFloat(recipe.consumptionChance);
            buf.writeBoolean(recipe.consumeMultipleFluids);
            buf.writeBoolean(recipe.acceptChaliceInput);
            buf.writeBoolean(recipe.copyNBTToOutputs);
        }
    }
}
