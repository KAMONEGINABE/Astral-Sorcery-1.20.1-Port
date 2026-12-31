package hellfirepvp.astralsorcery.common.crafting.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import hellfirepvp.astralsorcery.common.crafting.helper.RecipeHelper;
import hellfirepvp.astralsorcery.common.lib.RecipeSerializersAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Block Transmutation recipe: block -> block conversion via concentrated starlight.
 * Not a standard workbench recipe; checked programmatically against block states.
 */
public class BlockTransmutation implements Recipe<Container> {

    @Nonnull
    private final ResourceLocation id;
    @Nonnull
    private final List<Input> inputs;
    @Nonnull
    private final BlockState outputState;
    @Nonnull
    private final ItemStack outputDisplay;
    private final double starlightRequired;

    public BlockTransmutation(@Nonnull ResourceLocation id, @Nonnull List<Input> inputs,
                              @Nonnull BlockState outputState, @Nonnull ItemStack outputDisplay,
                              double starlightRequired) {
        this.id = id;
        this.inputs = List.copyOf(inputs);
        this.outputState = outputState;
        this.outputDisplay = outputDisplay;
        this.starlightRequired = starlightRequired;
    }

    /** All blocks that can be transmuted, in their item form. */
    @Nonnull
    public List<ItemStack> getInputDisplay() {
        return inputs.stream().flatMap(Input::blocks).distinct()
                .map(ItemStack::new).filter(stack -> !stack.isEmpty()).toList();
    }

    @Nonnull
    public BlockState getOutputState() {
        return outputState;
    }

    @Nonnull
    public ItemStack getOutputDisplay() {
        return outputDisplay.copy();
    }

    public double getStarlightRequired() {
        return starlightRequired;
    }

    public boolean matchesInput(@Nonnull BlockState state) {
        return inputs.stream().anyMatch(input -> input.matches(state));
    }

    @Override
    public boolean matches(@Nonnull Container inv, @Nonnull Level level) {
        return false; // Not matched via recipe manager
    }

    @Nonnull
    @Override
    public ItemStack assemble(@Nonnull Container inv, @Nonnull RegistryAccess access) {
        return outputDisplay.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Nonnull
    @Override
    public ItemStack getResultItem(@Nonnull RegistryAccess access) {
        return outputDisplay.copy();
    }

    @Nonnull
    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializersAS.BLOCK_TRANSMUTATION.get();
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {
        return RecipeTypesAS.BLOCK_TRANSMUTATION.get();
    }

    /** One possible input, either a single block or all blocks of a tag. */
    public record Input(@Nullable Block block, @Nullable TagKey<Block> tag) {

        public boolean matches(@Nonnull BlockState state) {
            return block != null ? state.is(block) : tag != null && state.is(tag);
        }

        @Nonnull
        private Stream<Block> blocks() {
            if (block != null) return Stream.of(block);
            return tag == null ? Stream.empty()
                    : Objects.requireNonNull(ForgeRegistries.BLOCKS.tags()).getTag(tag).stream();
        }

        @Nonnull
        private static Input fromJson(@Nonnull JsonObject json) {
            if (json.has("block")) {
                BlockState state = RecipeHelper.readBlockState(GsonHelper.getAsString(json, "block"));
                if (state.isAir()) {
                    throw new JsonSyntaxException("Block transmutation can not convert air into something!");
                }
                return new Input(state.getBlock(), null);
            }
            return tagged(new ResourceLocation(GsonHelper.getAsString(json, "tag")));
        }

        @Nonnull
        private static Input tagged(@Nonnull ResourceLocation name) {
            return new Input(null, TagKey.create(Registries.BLOCK, name));
        }

        @Nonnull
        private static Input fromNetwork(@Nonnull FriendlyByteBuf buf) {
            return buf.readBoolean() ? tagged(buf.readResourceLocation())
                    : new Input(buf.readRegistryIdSafe(Block.class), null);
        }

        private void toNetwork(@Nonnull FriendlyByteBuf buf) {
            buf.writeBoolean(tag != null);
            if (tag != null) {
                buf.writeResourceLocation(tag.location());
            } else {
                buf.writeRegistryId(ForgeRegistries.BLOCKS, Objects.requireNonNull(block));
            }
        }
    }

    public static class Serializer implements RecipeSerializer<BlockTransmutation> {

        @Nonnull
        @Override
        public BlockTransmutation fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            JsonElement inputJson = json.get("input");
            Stream<JsonElement> options = inputJson instanceof JsonArray array
                    ? StreamSupport.stream(array.spliterator(), false) : Stream.ofNullable(inputJson);
            List<Input> inputs = options
                    .map(option -> Input.fromJson(GsonHelper.convertToJsonObject(option, "input"))).toList();
            if (inputs.isEmpty()) {
                throw new JsonSyntaxException("A block transmutation has to have at least 1 input!");
            }
            BlockState output = readState(GsonHelper.getAsJsonObject(json, "output"));
            ItemStack display = json.has("display")
                    ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "display"))
                    : new ItemStack(output.getBlock());
            return new BlockTransmutation(id, inputs, output, display, GsonHelper.getAsFloat(json, "starlight"));
        }

        @Nonnull
        private static BlockState readState(@Nonnull JsonObject json) {
            BlockState state = RecipeHelper.readBlockState(GsonHelper.getAsString(json, "block"));
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "properties", new JsonArray())) {
                JsonObject entry = GsonHelper.convertToJsonObject(element, "property");
                String name = GsonHelper.getAsString(entry, "name");
                Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
                if (property == null) {
                    throw new JsonSyntaxException("Unknown property " + name + " of " + state.getBlock());
                }
                state = withValue(state, property, GsonHelper.getAsString(entry, "value"));
            }
            return state;
        }

        @Nonnull
        private static <T extends Comparable<T>> BlockState withValue(@Nonnull BlockState state,
                                                                      @Nonnull Property<T> property,
                                                                      @Nonnull String value) {
            return state.setValue(property, property.getValue(value).orElseThrow(() ->
                    new JsonSyntaxException("Unknown value " + value + " for property " + property.getName())));
        }

        @Nullable
        @Override
        public BlockTransmutation fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            List<Input> inputs = buf.readList(Input::fromNetwork);
            BlockState output = RecipeHelper.readBlockStateFromNetwork(buf);
            ItemStack display = buf.readItem();
            return new BlockTransmutation(id, inputs, output, display, buf.readDouble());
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull BlockTransmutation recipe) {
            buf.writeCollection(recipe.inputs, (out, input) -> input.toNetwork(out));
            RecipeHelper.writeBlockState(buf, recipe.outputState);
            buf.writeItem(recipe.outputDisplay);
            buf.writeDouble(recipe.starlightRequired);
        }
    }
}
