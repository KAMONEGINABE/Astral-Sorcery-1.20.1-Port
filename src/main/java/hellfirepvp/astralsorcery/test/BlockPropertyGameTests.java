package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.block.marble.BlockPillar;
import hellfirepvp.astralsorcery.common.block.marble.BlockPillar.PillarType;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class BlockPropertyGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 3, 4);

    @GameTest(template = PLATFORM)
    public void testRelayNeedsSupport(GameTestHelper helper) {
        Block relay = BlocksAS.SPECTRAL_RELAY.get();
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(CENTER, relay);
        helper.assertBlockPresent(relay, CENTER);
        helper.setBlock(CENTER.below(), Blocks.AIR);
        helper.assertBlockNotPresent(relay, CENTER);
        helper.succeed();
    }

    /** A comparator next to the relay is updated when an item is put on it. */
    @GameTest(template = PLATFORM)
    public void testRelayComparator(GameTestHelper helper) {
        BlockPos comparator = CENTER.north();
        helper.setBlock(CENTER.below(), Blocks.STONE);
        helper.setBlock(comparator.below(), Blocks.STONE);
        helper.setBlock(CENTER, BlocksAS.SPECTRAL_RELAY.get());
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState()
                .setValue(ComparatorBlock.FACING, Direction.SOUTH));
        ((BlockEntitySpectralRelay) helper.getBlockEntity(CENTER))
                .setHeldItem(new ItemStack(ItemsAS.AQUAMARINE.get()));
        helper.succeedWhen(() -> helper.assertBlockProperty(comparator, ComparatorBlock.POWERED, true));
    }

    /** Collector crystals of shrines can't be mined, those of players can. */
    @GameTest(template = PLATFORM)
    public void testCollectorCrystalHardness(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.COLLECTOR_CRYSTAL.get());
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos pos = helper.absolutePos(CENTER);
        BlockState state = helper.getBlockState(CENTER);
        helper.assertTrue(state.getDestroyProgress(player, helper.getLevel(), pos) <= 0,
                "A natural collector crystal should be unbreakable");
        ((BlockEntityCollectorCrystal) helper.getBlockEntity(CENTER)).updateData(player.getUUID(), false);
        helper.assertTrue(state.getDestroyProgress(player, helper.getLevel(), pos) > 0,
                "A player's collector crystal should be breakable");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testInfusedWoodColumnConnects(GameTestHelper helper) {
        Block column = BlocksAS.INFUSED_WOOD_COLUMN.get();
        for (int y = -1; y <= 1; y++) {
            helper.setBlock(CENTER.above(y), column);
        }
        helper.assertBlockProperty(CENTER.below(), BlockPillar.PILLAR_TYPE, PillarType.BOTTOM);
        helper.assertBlockProperty(CENTER, BlockPillar.PILLAR_TYPE, PillarType.MIDDLE);
        helper.assertBlockProperty(CENTER.above(), BlockPillar.PILLAR_TYPE, PillarType.TOP);
        helper.succeed();
    }

    /** Lights of illuminators are in nobody's way. */
    @GameTest(template = PLATFORM)
    public void flareLightsGiveWayToBlocksAndTrees(GameTestHelper helper) {
        BlockState light = BlocksAS.FLARE_LIGHT.get().defaultBlockState();
        helper.assertTrue(light.canBeReplaced(), "Blocks can be placed into the light");
        helper.assertTrue(light.is(BlockTags.REPLACEABLE_BY_TREES), "Trees grow through the light");
        helper.assertTrue(Blocks.AIR.defaultBlockState().is(BlockTags.REPLACEABLE_BY_TREES)
                || Blocks.OAK_LEAVES.defaultBlockState().is(BlockTags.REPLACEABLE_BY_TREES), "Keeps what trees replace");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void mobsWalkAroundPillars(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, BlocksAS.MARBLE_PILLAR.get());
        helper.assertTrue(WalkNodeEvaluator.getBlockPathTypeStatic(helper.getLevel(), helper.absolutePos(pos).mutable())
                == BlockPathTypes.BLOCKED, "Pillars block the way");
        helper.succeed();
    }
}
