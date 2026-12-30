package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.auxiliary.link.LinkHandler;
import hellfirepvp.astralsorcery.common.block.tile.BlockPrism;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Tests for starlight links created with the linking tool.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class StarlightLinkGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    private static final BlockPos CRYSTAL = new BlockPos(1, 1, 1);
    private static final BlockPos LENS = new BlockPos(4, 1, 1);
    private static final BlockPos OTHER_LENS = new BlockPos(7, 1, 1);
    private static final BlockPos PEDESTAL = new BlockPos(4, 1, 6);

    /** Links are directed, a new lens target replaces the old one, and sneak-clicking unlinks. */
    @GameTest(template = PLATFORM)
    public void testLensLinkIsDirectedAndReplaceable(GameTestHelper helper) {
        placeNetwork(helper);
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();

            link(helper, player, LENS, OTHER_LENS);
            assertTargets(helper, LENS, OTHER_LENS);
            assertTargets(helper, OTHER_LENS);

            link(helper, player, LENS, PEDESTAL);
            assertTargets(helper, LENS, PEDESTAL);

            click(helper, player, LENS);
            player.setShiftKeyDown(true);
            click(helper, player, PEDESTAL);
            assertTargets(helper, LENS);
            helper.succeed();
        });
    }

    /** Links must survive unloading and loading their blocks, but not breaking them. */
    @GameTest(template = PLATFORM)
    public void testLinksSurviveReload(GameTestHelper helper) {
        placeNetwork(helper);
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();
            link(helper, player, CRYSTAL, LENS);
            link(helper, player, LENS, PEDESTAL);
            reload(helper, CRYSTAL);
            reload(helper, LENS);
            reload(helper, PEDESTAL);
        });
        helper.runAfterDelay(10, () -> {
            assertTargets(helper, CRYSTAL, LENS);
            assertTargets(helper, LENS, PEDESTAL);

            helper.setBlock(LENS, Blocks.AIR);
            assertTargets(helper, CRYSTAL);
            assertTargets(helper, LENS);
            helper.succeed();
        });
    }

    /** A prism passes starlight on to several targets, and beams follow the links between the blocks. */
    @GameTest(template = PLATFORM)
    public void testPrismSplitsBeams(GameTestHelper helper) {
        placeNetwork(helper);
        helper.setBlock(LENS, BlocksAS.PRISM.get());
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();
            link(helper, player, CRYSTAL, LENS);
            link(helper, player, LENS, PEDESTAL);
            link(helper, player, LENS, OTHER_LENS);
            assertTargets(helper, LENS, PEDESTAL, OTHER_LENS);

            List<TransmissionLink> beams = List.of(
                    new TransmissionLink(helper.absolutePos(CRYSTAL), helper.absolutePos(LENS)),
                    new TransmissionLink(helper.absolutePos(LENS), helper.absolutePos(PEDESTAL)),
                    new TransmissionLink(helper.absolutePos(LENS), helper.absolutePos(OTHER_LENS)));
            List<TransmissionLink> actual = WorldNetworkHandler.getOrCreate(helper.getLevel())
                    .getReachableLinks(helper.absolutePos(CRYSTAL));
            helper.assertTrue(actual.equals(beams), "Beams must be " + beams + ", got " + actual);
            helper.succeed();
        });
    }

    /** Lenses and prisms stand on the side they are placed against, wherever the player looks. */
    @GameTest(template = PLATFORM)
    public void testPlacedAgainstClickedSide(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        for (Block block : List.of(BlocksAS.LENS.get(), BlocksAS.PRISM.get())) {
            for (Direction side : Direction.values()) {
                BlockPos pos = helper.absolutePos(LENS);
                BlockState state = block.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                        new ItemStack(block), new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false)));
                helper.assertTrue(state != null && state.getValue(BlockStateProperties.FACING) == side,
                        block + " placed on side " + side + " must face it, got " + state);
            }
        }
        helper.succeed();
    }

    /** The block state of a prism shows whether a colored lens is inserted. */
    @GameTest(template = PLATFORM)
    public void testPrismShowsInsertedLens(GameTestHelper helper) {
        helper.setBlock(LENS, BlocksAS.PRISM.get());
        if (!(helper.getBlockEntity(LENS) instanceof BlockEntityPrism prism)) {
            helper.fail("Prism has no block entity");
            return;
        }
        prism.setInsertedLens(new ItemStack(ItemsAS.COLORED_LENS_GROWTH.get()));
        helper.assertBlockProperty(LENS, BlockPrism.HAS_COLORED_LENS, true);
        helper.assertTrue(helper.getBlockEntity(LENS) == prism && prism.hasInsertedLens(),
                "The prism must keep its lens when the block state changes");
        prism.setInsertedLens(null);
        helper.assertBlockProperty(LENS, BlockPrism.HAS_COLORED_LENS, false);
        helper.succeed();
    }

    private static void placeNetwork(@Nonnull GameTestHelper helper) {
        helper.setBlock(CRYSTAL, BlocksAS.COLLECTOR_CRYSTAL.get());
        helper.setBlock(LENS, BlocksAS.LENS.get());
        helper.setBlock(OTHER_LENS, BlocksAS.LENS.get());
        helper.setBlock(PEDESTAL, BlocksAS.RITUAL_PEDESTAL.get());
    }

    /** Replaces a block entity by a copy loaded from its save data, like unloading and loading its chunk. */
    private static void reload(@Nonnull GameTestHelper helper, @Nonnull BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        BlockEntity old = helper.getBlockEntity(pos);
        BlockEntity loaded = BlockEntity.loadStatic(absolute, level.getBlockState(absolute),
                old.saveWithFullMetadata());
        helper.assertTrue(loaded != null, "Block entity must load from its own save data");
        old.onChunkUnloaded();
        old.setRemoved();
        level.setBlockEntity(loaded);
    }

    private static void link(@Nonnull GameTestHelper helper, @Nonnull Player player,
                             @Nonnull BlockPos from, @Nonnull BlockPos to) {
        click(helper, player, from);
        click(helper, player, to);
    }

    private static void click(@Nonnull GameTestHelper helper, @Nonnull Player player, @Nonnull BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        LinkHandler.handleInteraction(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new ItemStack(ItemsAS.LINKING_TOOL.get()),
                new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false));
    }

    private static void assertTargets(@Nonnull GameTestHelper helper, @Nonnull BlockPos from,
                                      @Nonnull BlockPos... expected) {
        List<BlockPos> actual = WorldNetworkHandler.getOrCreate(helper.getLevel())
                .getOutgoingTargets(helper.absolutePos(from));
        List<BlockPos> wanted = List.of(expected).stream().map(helper::absolutePos).toList();
        helper.assertTrue(actual.equals(wanted), from.toShortString() + " must link to " + wanted + ", got " + actual);
    }
}
