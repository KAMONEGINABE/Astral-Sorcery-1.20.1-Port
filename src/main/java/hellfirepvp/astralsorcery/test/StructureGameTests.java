/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.MatchableState;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.Map;

/** Tests that machines need the structure around them, in the shape it has in the original. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class StructureGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    /** High above the other tests, as the structures are larger than the platform. */
    private static final BlockPos CENTER = new BlockPos(4, 100, 4);

    @GameTest(template = PLATFORM)
    public void testMachinesNeedTheirStructure(GameTestHelper helper) {
        check(helper, altar(BlockAltar.AltarType.ATTUNEMENT), StructuresAS.getAltarAttunement(), 90);
        check(helper, altar(BlockAltar.AltarType.CONSTELLATION), StructuresAS.getAltarConstellation(), 118);
        check(helper, altar(BlockAltar.AltarType.RADIANCE), StructuresAS.getAltarRadiance(), 146);
        check(helper, BlocksAS.INFUSER.get().defaultBlockState(), StructuresAS.getInfuser(), 50);
        check(helper, BlocksAS.RITUAL_PEDESTAL.get().defaultBlockState(), StructuresAS.getRitualPedestal(), 168);
        check(helper, BlocksAS.ATTUNEMENT_ALTAR.get().defaultBlockState(), StructuresAS.getAttunementAltar(), 326);
        check(helper, BlocksAS.SPECTRAL_RELAY.get().defaultBlockState(), StructuresAS.getSpectralRelay(), 10);
        check(helper, BlocksAS.CELESTIAL_COLLECTOR_CRYSTAL.get().defaultBlockState(),
                StructuresAS.getEnhancedCollectorCrystal(), 67);
        check(helper, BlocksAS.GATEWAY.get().defaultBlockState(), StructuresAS.getGateway(), 54);
        check(helper, BlocksAS.FOUNTAIN.get().defaultBlockState(), StructuresAS.getFountain(), 488);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testSomeNeedNoStructure(GameTestHelper helper) {
        helper.assertTrue(place(helper, altar(BlockAltar.AltarType.DISCOVERY)).getRequiredStructure() == null,
                "The first altar needs no structure");
        helper.assertTrue(place(helper, BlocksAS.SPECTRAL_RELAY.get().defaultBlockState())
                .getRequiredStructure() == null, "Relays without a lens need no structure");
        helper.assertTrue(place(helper, BlocksAS.COLLECTOR_CRYSTAL.get().defaultBlockState())
                .getRequiredStructure() == null, "Only celestial collector crystals have a structure");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    /** The wand builds the structure for sneaking players in creative mode, and for nobody else. */
    @GameTest(template = PLATFORM)
    public void testWandBuildsStructure(GameTestHelper helper) {
        BlockEntityTick relay = place(helper, BlocksAS.SPECTRAL_RELAY.get().defaultBlockState());
        prepare(relay);
        Player player = helper.makeMockPlayer();
        useWand(helper, player);
        helper.assertFalse(relay.checkMultiblock(), "Must sneak");
        player.setShiftKeyDown(true);
        useWand(helper, player);
        helper.assertTrue(relay.checkMultiblock(), "Builds the structure");
        clear(helper, StructuresAS.getSpectralRelay());
        helper.succeed();
    }

    private static void useWand(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(CENTER);
        ItemsAS.WAND.get().doInteract(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new ItemStack(ItemsAS.WAND.get()), new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    /** A structure that breaks stops the ritual, and repairing it has the ritual start again. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testMachineNoticesChanges(GameTestHelper helper) {
        BlockPos center = CENTER.above(60);
        helper.setBlock(center, BlocksAS.RITUAL_PEDESTAL.get());
        BlockEntityRitualPedestal pedestal = (BlockEntityRitualPedestal) helper.getBlockEntity(center);
        PatternBlockArray structure = StructuresAS.getRitualPedestal();
        helper.runAfterDelay(15, () -> {
            helper.assertFalse(pedestal.hasMultiblock(), "Nothing built yet");
            structure.placeInWorld(helper.getLevel(), helper.absolutePos(center));
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(pedestal.hasMultiblock(), "Notices that the structure is complete");
            helper.assertTrue(pedestal.getUpdateTag().getBoolean("hasMultiblock"), "Clients are told");
            helper.setBlock(center.offset(4, -1, 0), Blocks.DIRT);
        });
        helper.runAfterDelay(45, () -> {
            helper.assertFalse(pedestal.hasMultiblock(), "Notices that the structure is broken");
            helper.succeed();
        });
    }

    private static void check(GameTestHelper helper, BlockState machine, PatternBlockArray structure, int size) {
        String name = structure.getDisplayName().getString();
        helper.assertTrue(structure.size() == size, name + " has " + structure.size() + " blocks");
        BlockEntityTick tile = place(helper, machine);
        prepare(tile);
        helper.assertTrue(tile.getRequiredStructure() == structure, name + " is needed");
        helper.assertFalse(tile.checkMultiblock(), name + " isn't there yet");

        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(CENTER);
        // Water of other tests may have come here, and would freeze liquid starlight
        structure.getPattern().keySet().forEach(pos -> BlockPos.betweenClosed(origin.offset(pos).offset(-1, -1, -1),
                origin.offset(pos).offset(1, 1, 1)).forEach(at -> {
                    if (!at.equals(origin)) {
                        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
                    }
                }));
        structure.placeInWorld(level, origin);
        helper.assertTrue(tile.checkMultiblock(), name + " is complete");

        for (Map.Entry<BlockPos, MatchableState> entry : structure.getPattern().entrySet()) {
            if (entry.getKey().equals(BlockPos.ZERO)) continue;
            BlockPos pos = origin.offset(entry.getKey());
            BlockState placed = level.getBlockState(pos);
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
            helper.assertFalse(structure.matches(level, origin), name + " without " + entry.getKey());
            level.setBlock(pos, placed, Block.UPDATE_KNOWN_SHAPE);
        }
        helper.assertTrue(tile.checkMultiblock(), name + " is repaired");
        clear(helper, structure);
    }

    /** Has the machine in the state in which it needs its structure. */
    private static void prepare(BlockEntityTick tile) {
        if (tile instanceof BlockEntitySpectralRelay relay) {
            relay.setHeldItem(new ItemStack(ItemsAS.GLASS_LENS.get()));
        } else if (tile instanceof BlockEntityCollectorCrystal crystal) {
            crystal.setCelestial(true);
        }
    }

    private static BlockEntityTick place(GameTestHelper helper, BlockState machine) {
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER, machine);
        return (BlockEntityTick) helper.getLevel().getBlockEntity(helper.absolutePos(CENTER));
    }

    /** From top to bottom, and without updates, so that nothing flows away. */
    private static void clear(GameTestHelper helper, PatternBlockArray structure) {
        structure.getPattern().keySet().stream()
                .sorted(Comparator.<BlockPos>comparingInt(pos -> -pos.getY()))
                .forEach(pos -> helper.getLevel().setBlock(helper.absolutePos(CENTER.offset(pos)),
                        Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE));
    }

    private static BlockState altar(BlockAltar.AltarType type) {
        return BlocksAS.ALTAR.get().defaultBlockState().setValue(BlockAltar.ALTAR_TYPE, type);
    }
}
