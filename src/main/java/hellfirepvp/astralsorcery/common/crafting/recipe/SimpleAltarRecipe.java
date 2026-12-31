package hellfirepvp.astralsorcery.common.crafting.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.helper.WrappedIngredient;
import hellfirepvp.astralsorcery.common.crafting.recipe.altar.AltarRecipeTypeHandler;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.lib.RecipeSerializersAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recipe for the crafting altar, read from the same JSON format the 1.16 mod uses.
 *
 * <p>Inputs always form a 5x5 grid. Lower altar tiers only offer part of its slots, see
 * {@link BlockAltar.AltarType#hasSlot(int)}. The starlight is the level the altar has to hold,
 * it is not used up. Relay inputs are asked for on spectral relays around the altar while crafting.</p>
 */
public class SimpleAltarRecipe implements Recipe<Container>, GatedRecipe.Progression {

    public static final int GRID_SIZE = 5;
    public static final int GRID_SLOTS = GRID_SIZE * GRID_SIZE;

    private final ResourceLocation id;
    private final BlockAltar.AltarType altarType;
    private final int duration;
    private final int starlight;
    private final NonNullList<Ingredient> inputs;

    private final List<ItemStack> outputs = new ArrayList<>();
    private final List<WrappedIngredient> relayInputs = new ArrayList<>();
    private final List<ResourceLocation> effects = new ArrayList<>();
    @Nullable
    private ResourceLocation focusConstellation = null;
    @Nullable
    private ResourceLocation customRecipeType = null;

    public SimpleAltarRecipe(@Nonnull ResourceLocation id, @Nonnull BlockAltar.AltarType altarType,
                             int duration, int starlight, @Nonnull NonNullList<Ingredient> inputs) {
        this.id = id;
        this.altarType = altarType;
        this.duration = duration;
        this.starlight = starlight;
        this.inputs = inputs;
    }

    /** Creates a recipe with the same base values, for the subclasses that change the result. */
    protected SimpleAltarRecipe(@Nonnull SimpleAltarRecipe other) {
        this(other.id, other.altarType, other.duration, other.starlight, other.inputs);
    }

    @Nonnull
    public BlockAltar.AltarType getAltarType() {
        return altarType;
    }

    public int getCraftDuration() {
        return duration;
    }

    public int getStarlightRequired() {
        return starlight;
    }

    @Nonnull
    public List<WrappedIngredient> getRelayInputs() {
        return Collections.unmodifiableList(relayInputs);
    }

    @Nonnull
    public List<ResourceLocation> getCraftingEffects() {
        return Collections.unmodifiableList(effects);
    }

    @Nullable
    public ResourceLocation getFocusConstellation() {
        return focusConstellation;
    }

    /** The first result, without anything that depends on the used ingredients. */
    @Nonnull
    public ItemStack getOutput() {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).copy();
    }

    /** The result to show for the given altar contents. */
    @Nonnull
    public ItemStack getOutputForRender(@Nonnull Iterable<ItemStack> inventoryContents) {
        return getOutput();
    }

    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        List<ItemStack> copies = new ArrayList<>();
        outputs.forEach(stack -> copies.add(stack.copy()));
        return copies;
    }

    public void onRecipeCompletion(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe craft) {}

    @Override
    @Nonnull
    public ProgressionTier getRequiredProgression() {
        return altarType.getRequiredProgression();
    }

    public boolean matches(@Nullable Player crafter, @Nonnull BlockEntityAltar altar,
                           boolean ignoreStarlightRequirement) {
        if (crafter == null) {
            return false;
        }
        boolean hasProgress = crafter.level().isClientSide()
                ? hasProgressionClient() : hasProgressionServer(crafter);
        if (!hasProgress || !altar.getAltarType().isAtLeast(altarType)) {
            return false;
        }
        if (focusConstellation != null) {
            IConstellation focus = altar.getFocusedConstellation();
            if (focus == null || !focus.getRegistryName().equals(focusConstellation)) {
                return false;
            }
        }
        if (!ignoreStarlightRequirement && altar.getStoredStarlight() < starlight) {
            return false;
        }
        return matchesGrid(altar.getInventory().toContainer());
    }

    private boolean matchesGrid(@Nonnull Container inv) {
        if (inv.getContainerSize() < GRID_SLOTS) {
            return false;
        }
        for (int slot = 0; slot < GRID_SLOTS; slot++) {
            Ingredient required = inputs.get(slot);
            ItemStack contained = inv.getItem(slot);
            if (required == Ingredient.EMPTY ? !contained.isEmpty() : !required.test(contained)) {
                return false;
            }
        }
        return true;
    }

    // ---- Subclass data ----

    public void deserializeAdditionalJson(@Nonnull JsonObject options) {}

    public void writeRecipeSync(@Nonnull FriendlyByteBuf buf) {}

    public void readRecipeSync(@Nonnull FriendlyByteBuf buf) {}

    // ---- Recipe ----

    @Override
    public boolean matches(@Nonnull Container inv, @Nonnull Level level) {
        return matchesGrid(inv);
    }

    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Container inv, @Nonnull RegistryAccess access) {
        return getOutput();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= GRID_SIZE && height >= GRID_SIZE;
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(@Nonnull RegistryAccess access) {
        return getOutput();
    }

    /** The 5x5 grid, with {@link Ingredient#EMPTY} in unused slots. */
    @Override
    @Nonnull
    public NonNullList<Ingredient> getIngredients() {
        return inputs;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    @Nonnull
    public ResourceLocation getId() {
        return id;
    }

    @Override
    @Nonnull
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializersAS.ALTAR.get();
    }

    @Override
    @Nonnull
    public RecipeType<?> getType() {
        return RecipeTypesAS.ALTAR.get();
    }

    public static class Serializer implements RecipeSerializer<SimpleAltarRecipe> {

        @Override
        @Nonnull
        public SimpleAltarRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            int tier = GsonHelper.getAsInt(json, "altar_type");
            BlockAltar.AltarType[] types = BlockAltar.AltarType.values();
            if (tier < 0 || tier >= types.length) {
                throw new JsonSyntaxException("Unknown altar_type " + tier);
            }
            SimpleAltarRecipe recipe = convert(new SimpleAltarRecipe(id, types[tier],
                    GsonHelper.getAsInt(json, "duration"), GsonHelper.getAsInt(json, "starlight"),
                    readGrid(types[tier], json)),
                    json.has("recipe_class") ? readKey(json, "recipe_class") : null);

            for (JsonElement output : GsonHelper.getAsJsonArray(json, "output")) {
                recipe.outputs.add(CraftingHelper.getItemStack(
                        GsonHelper.convertToJsonObject(output, "output"), true));
            }
            recipe.deserializeAdditionalJson(GsonHelper.getAsJsonObject(json, "options", new JsonObject()));
            if (json.has("focus_constellation")) {
                recipe.focusConstellation = readKey(json, "focus_constellation");
            }
            for (JsonElement input : GsonHelper.getAsJsonArray(json, "relay_inputs", new JsonArray())) {
                recipe.relayInputs.add(new WrappedIngredient(Ingredient.fromJson(input)));
            }
            for (JsonElement effect : GsonHelper.getAsJsonArray(json, "effects", new JsonArray())) {
                recipe.effects.add(new ResourceLocation(effect.getAsString()));
            }
            return recipe;
        }

        @Nonnull
        private static ResourceLocation readKey(@Nonnull JsonObject json, @Nonnull String name) {
            return new ResourceLocation(GsonHelper.getAsString(json, name));
        }

        @Nonnull
        private static SimpleAltarRecipe convert(@Nonnull SimpleAltarRecipe base, @Nullable ResourceLocation type) {
            if (type == null) {
                return base;
            }
            SimpleAltarRecipe recipe = AltarRecipeTypeHandler.convert(base, type);
            recipe.customRecipeType = type;
            return recipe;
        }

        @Nonnull
        private static NonNullList<Ingredient> readGrid(@Nonnull BlockAltar.AltarType type,
                                                        @Nonnull JsonObject json) {
            Map<Character, Ingredient> key = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
                if (entry.getKey().length() != 1) {
                    throw new JsonSyntaxException("Invalid key '" + entry.getKey() + "', must be one character");
                }
                key.put(entry.getKey().charAt(0), Ingredient.fromJson(entry.getValue()));
            }

            Set<Character> unused = new HashSet<>(key.keySet());
            NonNullList<Ingredient> grid = NonNullList.withSize(GRID_SLOTS, Ingredient.EMPTY);
            JsonArray pattern = GsonHelper.getAsJsonArray(json, "pattern");
            for (int row = 0; row < pattern.size(); row++) {
                String line = GsonHelper.convertToString(pattern.get(row), "pattern[" + row + "]");
                if (row >= GRID_SIZE || line.length() > GRID_SIZE) {
                    throw new JsonSyntaxException("Invalid pattern, 5x5 is the maximum");
                }
                for (int column = 0; column < line.length(); column++) {
                    char symbol = line.charAt(column);
                    if (symbol == '_' || symbol == '#' || symbol == ' ') {
                        continue;
                    }
                    int slot = row * GRID_SIZE + column;
                    Ingredient ingredient = key.get(symbol);
                    if (ingredient == null) {
                        throw new JsonSyntaxException("Pattern uses undefined key '" + symbol + "'");
                    }
                    if (!type.hasSlot(slot)) {
                        throw new JsonSyntaxException("Altar type " + type + " has no slot " + slot);
                    }
                    unused.remove(symbol);
                    grid.set(slot, ingredient);
                }
            }
            if (key.isEmpty() || !unused.isEmpty()) {
                throw new JsonSyntaxException("Pattern is empty or does not use the keys " + unused);
            }
            return grid;
        }

        @Override
        @Nonnull
        public SimpleAltarRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            BlockAltar.AltarType type = buf.readEnum(BlockAltar.AltarType.class);
            int duration = buf.readVarInt();
            int starlight = buf.readVarInt();
            NonNullList<Ingredient> grid = NonNullList.withSize(GRID_SLOTS, Ingredient.EMPTY);
            int filled = buf.readVarInt();
            for (int i = 0; i < filled; i++) {
                grid.set(buf.readVarInt(), Ingredient.fromNetwork(buf));
            }
            SimpleAltarRecipe recipe = convert(new SimpleAltarRecipe(id, type, duration, starlight, grid),
                    buf.readNullable(FriendlyByteBuf::readResourceLocation));
            recipe.outputs.addAll(buf.readList(FriendlyByteBuf::readItem));
            recipe.focusConstellation = buf.readNullable(FriendlyByteBuf::readResourceLocation);
            recipe.relayInputs.addAll(buf.readList(b -> new WrappedIngredient(Ingredient.fromNetwork(b))));
            recipe.effects.addAll(buf.readList(FriendlyByteBuf::readResourceLocation));
            recipe.readRecipeSync(buf);
            return recipe;
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull SimpleAltarRecipe recipe) {
            buf.writeEnum(recipe.altarType);
            buf.writeVarInt(recipe.duration);
            buf.writeVarInt(recipe.starlight);
            buf.writeVarInt((int) recipe.inputs.stream().filter(input -> input != Ingredient.EMPTY).count());
            for (int slot = 0; slot < GRID_SLOTS; slot++) {
                Ingredient input = recipe.inputs.get(slot);
                if (input != Ingredient.EMPTY) {
                    buf.writeVarInt(slot);
                    input.toNetwork(buf);
                }
            }
            buf.writeNullable(recipe.customRecipeType, FriendlyByteBuf::writeResourceLocation);
            buf.writeCollection(recipe.outputs, FriendlyByteBuf::writeItem);
            buf.writeNullable(recipe.focusConstellation, FriendlyByteBuf::writeResourceLocation);
            buf.writeCollection(recipe.relayInputs, (b, input) -> input.getIngredient().toNetwork(b));
            buf.writeCollection(recipe.effects, FriendlyByteBuf::writeResourceLocation);
            recipe.writeRecipeSync(buf);
        }
    }
}
