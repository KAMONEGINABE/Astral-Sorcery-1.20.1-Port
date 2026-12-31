/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;

import java.util.Optional;
import java.util.Set;

/**
 * Key perk that automatically voids common trash items (cobblestone, dirt,
 * gravel, etc.) from entity drops when the player kills a mob.
 * Logic in EventHandlerPerkEffects (LivingDropsEvent).
 */
public class KeyVoidTrash extends KeyPerk {

    public static final Set<Item> TRASH_ITEMS = Set.of(
            Items.DIRT,
            Items.COBBLESTONE,
            Items.ANDESITE,
            Items.DIORITE,
            Items.GRANITE,
            Items.STONE,
            Items.GRAVEL,
            Items.COBBLED_DEEPSLATE
    );

    /** Chance that a voided drop yields a random ore instead. */
    public static final float ORE_CHANCE = 0.02F;

    private static final SimpleWeightedRandomList<TagKey<Item>> ORES =
            SimpleWeightedRandomList.<TagKey<Item>>builder()
                    .add(Tags.Items.ORES_COAL, 5200)
                    .add(Tags.Items.ORES_IRON, 2500)
                    .add(Tags.Items.ORES_GOLD, 550)
                    .add(Tags.Items.ORES_LAPIS, 360)
                    .add(Tags.Items.ORES_REDSTONE, 700)
                    .add(Tags.Items.ORES_DIAMOND, 120)
                    .add(Tags.Items.ORES_EMERALD, 100)
                    .build();

    @Nonnull
    public static Optional<Item> getRandomOre(@Nonnull RandomSource random) {
        return ORES.getRandomValue(random)
                .flatMap(tag -> ForgeRegistries.ITEMS.tags().getTag(tag).getRandomElement(random));
    }

    public KeyVoidTrash(int x, int y) {
        super(AstralSorcery.key("key_void_trash"), x, y);
    }
}
