package hellfirepvp.astralsorcery.common.crafting.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import hellfirepvp.astralsorcery.common.crafting.recipe.interaction.InteractionResult;
import hellfirepvp.astralsorcery.common.crafting.recipe.interaction.InteractionResultRegistry;
import hellfirepvp.astralsorcery.common.crafting.recipe.interaction.ResultDropItem;
import hellfirepvp.astralsorcery.common.lib.RecipeSerializersAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.crafting.helper.RecipeHelper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * What happens when the liquids of two chalices meet. If several recipes match, one is picked by weight.
 */
public class LiquidInteraction implements Recipe<Container> {

    @Nonnull
    private final ResourceLocation id;
    @Nonnull
    private final FluidStack reactant1;
    @Nonnull
    private final FluidStack reactant2;
    private final float chanceConsumeReactant1;
    private final float chanceConsumeReactant2;
    private final int weight;
    @Nonnull
    private final InteractionResult result;

    public LiquidInteraction(@Nonnull ResourceLocation id, @Nonnull FluidStack reactant1, float chanceConsumeReactant1,
                             @Nonnull FluidStack reactant2, float chanceConsumeReactant2, int weight,
                             @Nonnull InteractionResult result) {
        this.id = id;
        this.reactant1 = reactant1;
        this.chanceConsumeReactant1 = chanceConsumeReactant1;
        this.reactant2 = reactant2;
        this.chanceConsumeReactant2 = chanceConsumeReactant2;
        this.weight = weight;
        this.result = result;
    }

    @Nonnull
    public FluidStack getReactant1() {
        return reactant1.copy();
    }

    @Nonnull
    public FluidStack getReactant2() {
        return reactant2.copy();
    }

    public int getWeight() {
        return weight;
    }

    @Nonnull
    public InteractionResult getResult() {
        return result;
    }

    /** The item this drops, or nothing if it does something else. */
    @Nonnull
    public ItemStack getOutputItem() {
        return result instanceof ResultDropItem drop ? drop.getOutput() : ItemStack.EMPTY;
    }

    public boolean matches(@Nonnull FluidStack fluid1, @Nonnull FluidStack fluid2) {
        return matchesInOrder(fluid1, fluid2) || matchesInOrder(fluid2, fluid1);
    }

    /** Whether this uses the same liquids, no matter how much of them. */
    public boolean hasSameReactants(@Nonnull LiquidInteraction other) {
        return reactant1.isFluidEqual(other.reactant1) && reactant2.isFluidEqual(other.reactant2)
                || reactant1.isFluidEqual(other.reactant2) && reactant2.isFluidEqual(other.reactant1);
    }

    private boolean matchesInOrder(@Nonnull FluidStack first, @Nonnull FluidStack second) {
        return first.containsFluid(reactant1) && second.containsFluid(reactant2);
    }

    /** Uses up the liquids, each by its chance. The tanks have to match. */
    public void consumeInputs(@Nonnull IFluidTank tank1, @Nonnull IFluidTank tank2, @Nonnull RandomSource random) {
        boolean inOrder = matchesInOrder(tank1.getFluid(), tank2.getFluid());
        if (random.nextFloat() < chanceConsumeReactant1) {
            (inOrder ? tank1 : tank2).drain(reactant1, IFluidHandler.FluidAction.EXECUTE);
        }
        if (random.nextFloat() < chanceConsumeReactant2) {
            (inOrder ? tank2 : tank1).drain(reactant2, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Nullable
    public static LiquidInteraction pickRecipe(@Nonnull List<LiquidInteraction> recipes, @Nonnull RandomSource random) {
        int total = recipes.stream().mapToInt(LiquidInteraction::getWeight).sum();
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (LiquidInteraction recipe : recipes) {
            roll -= recipe.getWeight();
            if (roll < 0) {
                return recipe;
            }
        }
        return null;
    }

    @Override
    public boolean matches(@Nonnull Container inv, @Nonnull Level level) {
        return false; // Not matched via recipe manager
    }

    @Nonnull
    @Override
    public ItemStack assemble(@Nonnull Container inv, @Nonnull RegistryAccess access) {
        return getOutputItem();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Nonnull
    @Override
    public ItemStack getResultItem(@Nonnull RegistryAccess access) {
        return getOutputItem();
    }

    @Nonnull
    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializersAS.LIQUID_INTERACTION.get();
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {
        return RecipeTypesAS.LIQUID_INTERACTION.get();
    }

    /** Reads and syncs the recipes. */
    public static class Serializer implements RecipeSerializer<LiquidInteraction> {

        @Nonnull
        @Override
        public LiquidInteraction fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            JsonObject resultJson = GsonHelper.getAsJsonObject(json, "result");
            ResourceLocation resultKey = new ResourceLocation(GsonHelper.getAsString(resultJson, "id"));
            InteractionResult result = InteractionResultRegistry.create(resultKey);
            if (result == null) {
                throw new JsonSyntaxException("Unknown result type: " + resultKey + "; expected one of "
                        + String.join(", ", InteractionResultRegistry.getKeysAsStrings()));
            }
            result.read(GsonHelper.getAsJsonObject(resultJson, "data"));
            return new LiquidInteraction(id,
                    readReactant(json, "reactant1"), GsonHelper.getAsFloat(json, "chanceConsumeReactant1"),
                    readReactant(json, "reactant2"), GsonHelper.getAsFloat(json, "chanceConsumeReactant2"),
                    GsonHelper.getAsInt(json, "weight"), result);
        }

        @Nonnull
        private static FluidStack readReactant(@Nonnull JsonObject json, @Nonnull String key) {
            CompoundTag tag = null;
            if (json.has(key + "Tag")) {
                String tagString = GsonHelper.getAsString(json, key + "Tag");
                try {
                    tag = TagParser.parseTag(tagString);
                } catch (CommandSyntaxException e) {
                    throw new JsonSyntaxException("Invalid tag: " + tagString, e);
                }
            }
            return new FluidStack(RecipeHelper.readFluid(json, key), GsonHelper.getAsInt(json, key + "Amount"), tag);
        }

        @Nullable
        @Override
        public LiquidInteraction fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            FluidStack reactant1 = buf.readFluidStack();
            FluidStack reactant2 = buf.readFluidStack();
            float chance1 = buf.readFloat();
            float chance2 = buf.readFloat();
            int weight = buf.readVarInt();
            InteractionResult result = InteractionResultRegistry.create(buf.readResourceLocation());
            if (result == null) {
                return null;
            }
            result.read(buf);
            return new LiquidInteraction(id, reactant1, chance1, reactant2, chance2, weight, result);
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull LiquidInteraction recipe) {
            buf.writeFluidStack(recipe.reactant1);
            buf.writeFluidStack(recipe.reactant2);
            buf.writeFloat(recipe.chanceConsumeReactant1);
            buf.writeFloat(recipe.chanceConsumeReactant2);
            buf.writeVarInt(recipe.weight);
            buf.writeResourceLocation(recipe.result.getId());
            recipe.result.write(buf);
        }
    }
}
