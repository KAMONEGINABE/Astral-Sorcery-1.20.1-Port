package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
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
    private static final ResourceLocation VOID_TRASH = AstralSorcery.key("key_void_trash");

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
        Player player = helper.makeMockPlayer();
        PlayerProgress progress = PlayerProgressHelper.getProgress(player);
        helper.assertTrue(progress != null, "Player should have progress data");
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        helper.assertTrue(getDrops(helper, Blocks.STONE, player, pickaxe).get(0).is(Items.COBBLESTONE),
                "Cobblestone should drop without the perk");

        progress.allocatePerk(VOID_TRASH);
        int ores = 0;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack drop : getDrops(helper, Blocks.STONE, player, pickaxe)) {
                helper.assertTrue(drop.is(Tags.Items.ORES), "Only ores may replace trash, was " + drop);
                ores++;
            }
        }
        helper.assertTrue(ores > 0 && ores < 100, "About 2 percent should turn into ore, was " + ores);
        helper.assertTrue(!getDrops(helper, Blocks.DIAMOND_ORE, player, pickaxe).isEmpty(), "Other drops are kept");
        helper.succeed();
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

    private static List<ItemStack> getDrops(GameTestHelper helper, Block block, Player player, ItemStack tool) {
        return Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO),
                null, player, tool);
    }
}
