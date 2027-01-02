package hellfirepvp.astralsorcery.client.util;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Client-only utilities for working with {@link Ingredient} display.
 *
 * <p>1.16 -> 1.20 changes:
 * MathHelper -> Mth,
 * ingredient.hasNoMatchingItems() -> ingredient.isEmpty(),
 * ingredient.getMatchingStacks() -> ingredient.getItems()</p>
 */
public class IngredientHelper {

    @Nonnull
    public static ItemStack getRandomVisibleStack(@Nonnull Ingredient ingredient) {
        return getRandomVisibleStack(ingredient, 0);
    }

    @Nonnull
    public static ItemStack getRandomVisibleStack(@Nonnull Ingredient ingredient, long tick) {
        List<ItemStack> applicable = getVisibleItemStacks(ingredient);
        if (applicable.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int mod = (int) ((tick / 20L) % applicable.size());
        return applicable.get(Mth.clamp(mod, 0, applicable.size() - 1));
    }

    @Nonnull
    public static List<ItemStack> getVisibleItemStacks(@Nonnull Ingredient ingredient) {
        if (ingredient.isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(ingredient.getItems());
    }

    /** Servers only send the items of an ingredient, so this looks for the biggest tag that has the same ones. */
    @Nonnull
    public static Optional<TagKey<Item>> guessTag(@Nonnull Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return Optional.empty();
        }
        return items[0].getTags()
                .filter(tag -> BuiltInRegistries.ITEM.getTag(tag).stream()
                        .allMatch(holders -> holders.stream().allMatch(item -> ingredient.test(new ItemStack(item)))))
                .max(Comparator.comparingInt(tag -> BuiltInRegistries.ITEM.getTag(tag).map(HolderSet::size).orElse(0)));
    }
}
