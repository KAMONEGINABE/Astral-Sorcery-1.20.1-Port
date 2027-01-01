package hellfirepvp.astralsorcery.common.util;

import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Picks ores at random, rare ones less often. */
public final class RandomOres {

    public static final RandomOres MINERALIS_RITUAL = new RandomOres(
            SimpleWeightedRandomList.<TagKey<Block>>builder()
                    .add(Tags.Blocks.ORES_COAL, 5200)
                    .add(Tags.Blocks.ORES_IRON, 2500)
                    .add(Tags.Blocks.ORES_GOLD, 440)
                    .add(Tags.Blocks.ORES_LAPIS, 200)
                    .add(Tags.Blocks.ORES_REDSTONE, 600)
                    .add(Tags.Blocks.ORES_EMERALD, 60)
                    .add(Tags.Blocks.ORES_DIAMOND, 40)
                    .build());

    /** The perk that turns stone into ore finds the same ores. */
    public static final RandomOres STONE_ENRICHMENT = MINERALIS_RITUAL;

    public static final RandomOres VOID_TRASH_REWARD = new RandomOres(
            SimpleWeightedRandomList.<TagKey<Block>>builder()
                    .add(Tags.Blocks.ORES_COAL, 5200)
                    .add(Tags.Blocks.ORES_IRON, 2500)
                    .add(Tags.Blocks.ORES_GOLD, 550)
                    .add(Tags.Blocks.ORES_LAPIS, 360)
                    .add(Tags.Blocks.ORES_REDSTONE, 700)
                    .add(Tags.Blocks.ORES_DIAMOND, 120)
                    .add(Tags.Blocks.ORES_EMERALD, 100)
                    .build());

    private final SimpleWeightedRandomList<TagKey<Block>> ores;

    private RandomOres(@Nonnull SimpleWeightedRandomList<TagKey<Block>> ores) {
        this.ores = ores;
    }

    /** An ore that is found in stone. */
    @Nonnull
    public Optional<Block> getRandomBlock(@Nonnull RandomSource random) {
        return ores.getRandomValue(random).flatMap(tag -> {
            List<Block> blocks = Objects.requireNonNull(ForgeRegistries.BLOCKS.tags()).getTag(tag).stream()
                    .filter(RandomOres::isAllowed).toList();
            return Util.getRandomSafe(blocks, random);
        });
    }

    private static boolean isAllowed(@Nonnull Block block) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        return id != null && !CommonConfig.CONFIG.modidOreBlacklist.get().contains(id.getNamespace())
                && !block.defaultBlockState().is(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE);
    }
}
