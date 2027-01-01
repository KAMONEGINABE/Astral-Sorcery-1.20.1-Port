package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.auxiliary.TransmutationHelper;
import hellfirepvp.astralsorcery.common.auxiliary.link.LinkHandler;
import hellfirepvp.astralsorcery.common.block.tile.BlockPrism;
import hellfirepvp.astralsorcery.common.item.lens.ItemColoredLens.LensColor;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.starlight.StarlightGraph;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Set;

/**
 * Tests for starlight links created with the linking tool.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class StarlightLinkGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    private static final BlockPos CRYSTAL = new BlockPos(1, 2, 1);
    private static final BlockPos LENS = new BlockPos(4, 2, 1);
    private static final BlockPos OTHER_LENS = new BlockPos(7, 2, 1);
    private static final BlockPos PEDESTAL = new BlockPos(4, 2, 6);

    /** Links are directed, a new lens target replaces the old one, and sneak-clicking unlinks. */
    @GameTest(template = PLATFORM)
    public void testLensLinkIsDirectedAndReplaceable(GameTestHelper helper) {
        placeNetwork(helper);
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();

            click(helper, player, LENS);
            click(helper, player, OTHER_LENS);
            assertTargets(helper, LENS, OTHER_LENS);
            assertTargets(helper, OTHER_LENS);

            // The lens stays selected
            click(helper, player, PEDESTAL);
            assertTargets(helper, LENS, PEDESTAL);

            player.setShiftKeyDown(true);
            click(helper, player, PEDESTAL);
            assertTargets(helper, LENS);
            stopLinking(player);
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

            // Links to a broken block stay, in case it is replaced
            helper.setBlock(LENS, Blocks.AIR);
            assertTargets(helper, CRYSTAL, LENS);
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

            Set<TransmissionLink> beams = Set.of(
                    new TransmissionLink(helper.absolutePos(CRYSTAL), helper.absolutePos(LENS)),
                    new TransmissionLink(helper.absolutePos(LENS), helper.absolutePos(PEDESTAL)),
                    new TransmissionLink(helper.absolutePos(LENS), helper.absolutePos(OTHER_LENS)));
            Set<TransmissionLink> actual = WorldNetworkHandler.getOrCreate(helper.getLevel())
                    .getActiveLinks(helper.absolutePos(CRYSTAL));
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
        prism.setLensColor(LensColor.GROWTH);
        helper.assertBlockProperty(LENS, BlockPrism.HAS_COLORED_LENS, true);
        helper.assertTrue(helper.getBlockEntity(LENS) == prism && prism.getLensColor() == LensColor.GROWTH,
                "The prism must keep its lens when the block state changes");
        prism.setLensColor(null);
        helper.assertBlockProperty(LENS, BlockPrism.HAS_COLORED_LENS, false);
        helper.succeed();
    }

    /** Sneaking when selecting a block removes all its links. */
    @GameTest(template = PLATFORM)
    public void testSneakingUnlinksAll(GameTestHelper helper) {
        placeNetwork(helper);
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();
            click(helper, player, CRYSTAL);
            click(helper, player, LENS);
            click(helper, player, OTHER_LENS);
            assertTargets(helper, CRYSTAL, LENS, OTHER_LENS);
            stopLinking(player);

            player.setShiftKeyDown(true);
            click(helper, player, CRYSTAL);
            assertTargets(helper, CRYSTAL);
            player.setShiftKeyDown(false);
            click(helper, player, LENS);
            click(helper, player, CRYSTAL);
            assertTargets(helper, LENS);
            stopLinking(player);
            helper.succeed();
        });
    }

    /** Solid blocks stop starlight, but not glass, and not with a spectral lens. */
    @GameTest(template = PLATFORM)
    public void testBlocksStopStarlight(GameTestHelper helper) {
        placeNetwork(helper);
        helper.runAfterDelay(5, () -> {
            link(helper, helper.makeMockPlayer(), LENS, OTHER_LENS);
            BlockPos between = new BlockPos(5, 2, 1);
            assertOpen(helper, true);
            helper.setBlock(between, Blocks.STONE);
            assertOpen(helper, false);
            helper.setBlock(between, Blocks.GLASS);
            assertOpen(helper, true);
            helper.setBlock(between, Blocks.STONE);
            BlockEntityLens lens = (BlockEntityLens) helper.getBlockEntity(LENS);
            lens.setLensColor(LensColor.SPECTRAL);
            assertOpen(helper, true);
            lens.setLensColor(null);
            assertOpen(helper, false);
            helper.setBlock(between, Blocks.AIR);
            assertOpen(helper, true);
            helper.succeed();
        });
    }

    /** Crystals of shrines link themselves to crafting tables below and turn them into altars. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testShrineCrystalTransmutesCraftingTable(GameTestHelper helper) {
        BlockPos crystal = new BlockPos(4, 4, 4);
        BlockPos table = new BlockPos(4, 2, 4);
        helper.setBlock(crystal, BlocksAS.COLLECTOR_CRYSTAL.get());
        helper.runAfterDelay(5, () -> {
            helper.setBlock(table, Blocks.CRAFTING_TABLE);
            assertTargets(helper, crystal, table);
            TransmutationHelper.receiveStarlight(helper.getLevel(), helper.absolutePos(table), 50);
            helper.assertBlockPresent(Blocks.CRAFTING_TABLE, table);
            TransmutationHelper.receiveStarlight(helper.getLevel(), helper.absolutePos(table), 50);
            helper.assertBlockPresent(BlocksAS.ALTAR.get(), table);
            assertTargets(helper, crystal, table);
            helper.setBlock(table, Blocks.AIR);
            assertTargets(helper, crystal);
            helper.succeed();
        });
    }

    /** Crystals placed by players are linked by hand, to any block. */
    @GameTest(template = PLATFORM)
    public void testPlayerCrystalHasNoAutoLinks(GameTestHelper helper) {
        helper.setBlock(CRYSTAL, BlocksAS.COLLECTOR_CRYSTAL.get());
        Player player = helper.makeMockPlayer();
        ((BlockEntityCollectorCrystal) helper.getBlockEntity(CRYSTAL)).updateData(player.getUUID(), false);
        helper.runAfterDelay(5, () -> {
            BlockPos table = new BlockPos(1, 2, 3);
            helper.setBlock(table, Blocks.CRAFTING_TABLE);
            assertTargets(helper, CRYSTAL);
            link(helper, player, CRYSTAL, table);
            assertTargets(helper, CRYSTAL, table);
            helper.succeed();
        });
    }

    /** The beam of a growth lens lets crops grow, a damage lens hurts mobs. */
    @GameTest(template = PLATFORM, timeoutTicks = 400)
    public void testColoredLensEffects(GameTestHelper helper) {
        BlockPos crop = new BlockPos(4, 2, 6);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, Blocks.WHEAT);
        helper.setBlock(LENS, BlocksAS.LENS.get());
        helper.setBlock(OTHER_LENS, BlocksAS.LENS.get());
        BlockPos end = new BlockPos(7, 2, 7);
        helper.setBlock(end, Blocks.STONE);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 2, 4));
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();
            link(helper, player, LENS, new BlockPos(4, 2, 7));
            link(helper, player, OTHER_LENS, end);
            ((BlockEntityLens) helper.getBlockEntity(LENS)).setLensColor(LensColor.GROWTH);
            ((BlockEntityLens) helper.getBlockEntity(OTHER_LENS)).setLensColor(LensColor.DAMAGE);
        });
        helper.onEachTick(() -> {
            ((BlockEntityLens) helper.getBlockEntity(LENS)).transmissionTick(1F);
            ((BlockEntityLens) helper.getBlockEntity(OTHER_LENS)).transmissionTick(1F);
        });
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(crop, BlockStateProperties.AGE_7, 7);
            helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "The cow must be hurt");
        });
    }

    /** A break lens breaks blocks in its way, a fire lens smelts them. */
    @GameTest(template = PLATFORM, timeoutTicks = 400)
    public void testLensesBreakAndSmeltBlocks(GameTestHelper helper) {
        BlockPos broken = new BlockPos(4, 2, 3);
        BlockPos smelted = new BlockPos(7, 2, 3);
        helper.setBlock(broken, Blocks.DIRT);
        helper.setBlock(smelted, Blocks.SAND);
        helper.setBlock(LENS, BlocksAS.LENS.get());
        helper.setBlock(OTHER_LENS, BlocksAS.LENS.get());
        helper.runAfterDelay(5, () -> {
            Player player = helper.makeMockPlayer();
            link(helper, player, LENS, new BlockPos(4, 2, 6));
            link(helper, player, OTHER_LENS, new BlockPos(7, 2, 6));
            ((BlockEntityLens) helper.getBlockEntity(LENS)).setLensColor(LensColor.BREAK);
            ((BlockEntityLens) helper.getBlockEntity(OTHER_LENS)).setLensColor(LensColor.FIRE);
        });
        helper.onEachTick(() -> {
            ((BlockEntityLens) helper.getBlockEntity(LENS)).transmissionTick(1F);
            ((BlockEntityLens) helper.getBlockEntity(OTHER_LENS)).transmissionTick(1F);
        });
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, broken);
            helper.assertBlockPresent(Blocks.GLASS, smelted);
        });
    }

    /** Lenses saved by older versions keep their colors and give back the crystals put into them. */
    @GameTest(template = PLATFORM)
    public void testOldLensSaves(GameTestHelper helper) {
        helper.setBlock(LENS, BlocksAS.LENS.get());
        helper.setBlock(OTHER_LENS, BlocksAS.PRISM.get());
        CompoundTag lensTag = new CompoundTag();
        lensTag.putString("colorOverlay", "astralsorcery:fire");
        lensTag.put("heldCrystal", new ItemStack(ItemsAS.ROCK_CRYSTAL.get()).save(new CompoundTag()));
        BlockEntityLens lens = (BlockEntityLens) helper.getBlockEntity(LENS);
        lens.readCustomNBT(lensTag);
        CompoundTag prismTag = new CompoundTag();
        prismTag.put("insertedLens", LensColor.PUSH.createStack().save(new CompoundTag()));
        BlockEntityLens prism = (BlockEntityLens) helper.getBlockEntity(OTHER_LENS);
        prism.readCustomNBT(prismTag);
        helper.assertTrue(lens.getLensColor() == LensColor.FIRE, "The lens must be red");
        helper.assertTrue(prism.getLensColor() == LensColor.PUSH, "The prism must have a push lens");
        helper.succeedWhen(() -> {
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(LENS)).inflate(2),
                    item -> item.getItem().is(ItemsAS.ROCK_CRYSTAL.get())).isEmpty(), "The crystal must drop");
            helper.assertBlockProperty(OTHER_LENS, BlockPrism.HAS_COLORED_LENS, true);
        });
    }

    private static void assertOpen(@Nonnull GameTestHelper helper, boolean open) {
        boolean actual = WorldNetworkHandler.getOrCreate(helper.getLevel()).getGraph()
                .getLinksFrom(helper.absolutePos(LENS)).stream().allMatch(StarlightGraph.Link::isOpen);
        helper.assertTrue(actual == open, "The link must " + (open ? "let starlight through" : "be blocked"));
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
        stopLinking(player);
    }

    private static void stopLinking(@Nonnull Player player) {
        LinkHandler.clearSession(player.getUUID());
        player.setShiftKeyDown(false);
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
