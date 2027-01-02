package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.block.foliage.BlockGlowFlower;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyVoidTrash;
import hellfirepvp.astralsorcery.common.world.feature.SpreadAbovePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Tests for block drops, the void trash perk and the tags other features rely on.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class DropsAndTagsGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    /** Silk touch used to drop several ore blocks for one, which could be repeated forever. */
    @GameTest(template = PLATFORM)
    public void testRockCrystalOreNeverDropsItself(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(Enchantments.SILK_TOUCH, 1);
        List<ItemStack> drops = getDrops(helper, BlocksAS.ROCK_CRYSTAL_ORE.get(), helper.makeMockPlayer(), pickaxe);
        helper.assertTrue(drops.size() >= 2 && drops.size() <= 5, "Expected 2 to 5 crystals, was " + drops);
        helper.assertTrue(drops.stream().allMatch(stack -> stack.is(ItemsAS.ROCK_CRYSTAL.get())),
                "Only crystals should drop, was " + drops);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testVoidTrashPerkVoidsMinedCobblestone(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> assertTrashIsVoided(helper, player));
        helper.succeed();
    }

    private static void assertTrashIsVoided(GameTestHelper helper, Player player) {
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        helper.assertTrue(getDrops(helper, Blocks.STONE, player, pickaxe).get(0).is(Items.COBBLESTONE),
                "Cobblestone should drop without the perk");

        PerkGameTests.allocate(player, KeyVoidTrash.class);
        int ores = 0;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack drop : getDrops(helper, Blocks.STONE, player, pickaxe)) {
                helper.assertTrue(drop.is(Tags.Items.ORES), "Only ores may replace trash, was " + drop);
                ores++;
            }
        }
        helper.assertTrue(ores > 0 && ores < 100, "About 2 percent should turn into ore, was " + ores);
        helper.assertTrue(!getDrops(helper, Blocks.DIAMOND_ORE, player, pickaxe).isEmpty(), "Other drops are kept");
    }

    @GameTest(template = PLATFORM)
    public void testTagsAreFilled(GameTestHelper helper) {
        helper.assertTrue(BlocksAS.STARMETAL.get().defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS), "beacon base");
        helper.assertTrue(BlocksAS.MARBLE_RAW.get().defaultBlockState().is(TagsAS.Blocks.MARBLE), "marble");
        helper.assertTrue(BlocksAS.STARMETAL_ORE.get().defaultBlockState().is(TagsAS.Blocks.ORES), "ores");
        helper.assertTrue(new ItemStack(ItemsAS.TOME.get()).is(ItemTags.LECTERN_BOOKS), "lectern books");
        helper.assertTrue(new ItemStack(ItemsAS.AQUAMARINE.get()).is(TagsAS.Items.FORGE_GEM_AQUAMARINE), "aquamarine");
        helper.succeed();
    }

    /** They are found in caves, where there is no soil. */
    @GameTest(template = PLATFORM)
    public void testGlowFlowersGrowWithoutSoil(GameTestHelper helper) {
        BlockGlowFlower flower = BlocksAS.GLOW_FLOWER.get();
        BlockPos floor = new BlockPos(2, 2, 2);
        for (Block ground : List.of(Blocks.STONE, Blocks.SNOW_BLOCK, Blocks.GRASS_BLOCK)) {
            helper.setBlock(floor, ground);
            helper.assertTrue(flower.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(floor.above())),
                    "Should grow on " + ground);
        }
        helper.setBlock(floor, Blocks.AIR);
        helper.assertFalse(flower.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(floor.above())),
                "Should not float");
        helper.assertTrue(flower.getSuspiciousEffect() == MobEffects.LUCK, "Stew should give luck");

        RandomSource random = RandomSource.create(5);
        SpreadAbovePlacement placement = new SpreadAbovePlacement(32);
        int below = 0;
        for (int i = 0; i < 1000; i++) {
            int y = placement.getPositions(null, random, new BlockPos(0, 68, 0)).findFirst().orElseThrow().getY();
            helper.assertTrue(y >= 0 && y < 100, "Height " + y);
            below += y < 60 ? 1 : 0;
        }
        helper.assertTrue(below > 500 && below < 700, "Most should be in the caves, was " + below);
        helper.assertTrue(placement.getPositions(null, random, new BlockPos(0, -40, 0)).findAny().isEmpty(),
                "Nothing below the old bottom of the world");
        helper.succeed();
    }

    private static List<ItemStack> getDrops(GameTestHelper helper, Block block, Player player, ItemStack tool) {
        return Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO),
                null, player, tool);
    }
}
