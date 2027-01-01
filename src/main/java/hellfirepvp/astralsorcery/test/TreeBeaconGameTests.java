package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTreeBeacon;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTreeBeaconComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The tree beacon: catching trees, harvesting them and giving them back. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class TreeBeaconGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos BEACON = new BlockPos(1, 2, 4);
    private static final BlockPos SAPLING = new BlockPos(5, 2, 4);

    private static BlockEntityTreeBeacon placeBeacon(GameTestHelper helper) {
        helper.setBlock(BEACON.below(), Blocks.STONE);
        helper.setBlock(BEACON, BlocksAS.TREE_BEACON.get());
        if (helper.getBlockEntity(BEACON) instanceof BlockEntityTreeBeacon beacon) {
            return beacon;
        }
        throw new IllegalStateException("Expected a tree beacon");
    }

    /** A birch has always the same shape of leaves, and never more than 7 logs. */
    private static void growBirch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(SAPLING);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        BlockState sapling = Blocks.BIRCH_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE, 1);
        for (int tries = 0; tries < 20 && !level.getBlockState(pos).is(BlocksAS.TREE_BEACON_COMPONENT.get())
                && !level.getBlockState(pos).is(BlockTags.LOGS); tries++) {
            level.setBlock(pos, sapling, 3);
            ((SaplingBlock) Blocks.BIRCH_SAPLING).advanceTree(level, pos, sapling, level.getRandom());
        }
    }

    private static int countComponents(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(SAPLING);
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, 0, -3), center.offset(3, 9, 3))) {
            if (helper.getLevel().getBlockEntity(pos) instanceof BlockEntityTreeBeaconComponent) {
                count++;
            }
        }
        return count;
    }

    private static AABB around(GameTestHelper helper) {
        return AABB.ofSize(Vec3.atCenterOf(helper.absolutePos(BEACON)), 8, 8, 8);
    }

    /** Trees nearby turn into components, and back when the beacon is removed. */
    @GameTest(template = PLATFORM)
    public static void testTreeIsCaughtAndReleased(GameTestHelper helper) {
        BlockEntityTreeBeacon beacon = placeBeacon(helper);
        growBirch(helper);
        int count = countComponents(helper);
        helper.assertTrue(count > 30, "The tree should turn into components, found " + count);
        helper.assertTrue(beacon.getComponentCount() == count,
                "The beacon should know all its components, knows " + beacon.getComponentCount() + " of " + count);
        BlockPos trunk = helper.absolutePos(SAPLING);
        helper.assertTrue(helper.getLevel().getBlockEntity(trunk) instanceof BlockEntityTreeBeaconComponent log
                        && log.getFakedState().is(Blocks.BIRCH_LOG) && log.getTreeBeaconPos().equals(beacon.getBlockPos()),
                "The trunk should look like a log and belong to the beacon");

        CompoundTag saved = beacon.saveWithoutMetadata();
        BlockEntityTreeBeacon loaded = new BlockEntityTreeBeacon(beacon.getBlockPos(), beacon.getBlockState());
        loaded.load(saved);
        helper.assertTrue(loaded.getComponentCount() == count, "The components should be saved");

        helper.getLevel().destroyBlock(helper.absolutePos(BEACON), false);
        helper.assertTrue(countComponents(helper) == 0, "No component should be left without the beacon");
        helper.assertBlockPresent(Blocks.BIRCH_LOG, SAPLING);
        helper.succeed();
    }

    /** Without a beacon in range, trees are just trees. */
    @GameTest(template = PLATFORM)
    public static void testTreeWithoutBeacon(GameTestHelper helper) {
        placeBeacon(helper);
        helper.setBlock(BEACON, Blocks.AIR);
        growBirch(helper);
        helper.assertBlockPresent(Blocks.BIRCH_LOG, SAPLING);
        helper.assertTrue(countComponents(helper) == 0, "Nothing should be caught without a beacon");
        helper.succeed();
    }

    /** Starlight makes the beacon harvest, which yields logs but leaves the tree almost untouched. */
    @GameTest(template = PLATFORM)
    public static void testStarlightHarvest(GameTestHelper helper) {
        BlockEntityTreeBeacon beacon = placeBeacon(helper);
        growBirch(helper);
        int count = beacon.getComponentCount();
        beacon.receiveStarlight(9_000_000, ConstellationsAS.AEVITAS.getRegistryName());
        beacon.tick();
        int logs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).stream()
                .filter(item -> item.getItem().is(ItemTags.LOGS)).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(logs > 0, "The harvest should drop logs around the beacon");
        helper.assertTrue(beacon.getComponentCount() > count - 5 && countComponents(helper) == beacon.getComponentCount(),
                "The tree should stay almost untouched");
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).forEach(ItemEntity::discard);
        helper.getLevel().destroyBlock(helper.absolutePos(BEACON), false);
        helper.succeed();
    }
}
