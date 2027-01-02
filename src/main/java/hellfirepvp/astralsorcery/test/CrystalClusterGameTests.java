package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.block.tile.BlockCelestialCrystalCluster;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster.GrowthStageType;
import hellfirepvp.astralsorcery.common.item.block.ItemBlockCrystalCluster;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class CrystalClusterGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 3, 4);

    /** The time of day decides what a gem crystal becomes, and each drops another gem. */
    @GameTest(template = PLATFORM, batch = "gem_crystals")
    public void testGemDependsOnTime(GameTestHelper helper) {
        long time = helper.getLevel().getDayTime();
        Map<Integer, GrowthStageType> expected = Map.of(6000, GrowthStageType.STAGE_2_DAY,
                18000, GrowthStageType.STAGE_2_NIGHT, 12500, GrowthStageType.STAGE_2_SKY);
        Map<GrowthStageType, Item> gems = Map.of(GrowthStageType.STAGE_2_DAY, ItemsAS.PERK_GEM_DAY.get(),
                GrowthStageType.STAGE_2_NIGHT, ItemsAS.PERK_GEM_NIGHT.get(),
                GrowthStageType.STAGE_2_SKY, ItemsAS.PERK_GEM_SKY.get());
        helper.setBlock(CENTER.below(), Blocks.STONE);
        expected.forEach((at, stage) -> {
            helper.getLevel().setDayTime(at);
            GrowthStageType grown = GrowthStageType.STAGE_0.grow(helper.getLevel()).grow(helper.getLevel());
            helper.assertTrue(grown == stage, "Should become " + stage + " at " + at + ", but was " + grown);
            helper.setBlock(CENTER, BlocksAS.GEM_CRYSTAL_CLUSTER.get().defaultBlockState()
                    .setValue(BlockGemCrystalCluster.STAGE, stage));
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(),
                    helper.absolutePos(CENTER), helper.getBlockEntity(CENTER));
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(gems.get(stage)), stage + " dropped " + drops);
        });
        helper.getLevel().setDayTime(time);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testClustersNeedSupport(GameTestHelper helper) {
        for (Block cluster : List.of(BlocksAS.GEM_CRYSTAL_CLUSTER.get(), BlocksAS.CELESTIAL_CRYSTAL_CLUSTER.get())) {
            helper.setBlock(CENTER.below(), Blocks.STONE);
            helper.setBlock(CENTER, cluster);
            helper.assertBlockPresent(cluster, CENTER);
            helper.setBlock(CENTER.below(), Blocks.AIR);
            helper.assertBlockNotPresent(cluster, CENTER);
        }
        helper.succeed();
    }

    /** Stacks place the stage they have. */
    @GameTest(template = PLATFORM)
    public void testItemsKeepStage(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        Player player = helper.makeMockPlayer();
        for (ItemBlockCrystalCluster item : List.of(ItemsAS.CELESTIAL_CRYSTAL_CLUSTER_ITEM.get(),
                ItemsAS.GEM_CRYSTAL_CLUSTER_ITEM.get())) {
            List<ItemStack> stages = item.createStages();
            helper.assertTrue(stages.size() == 5, "There should be 5 stages");
            for (int i = 0; i < stages.size(); i++) {
                helper.setBlock(CENTER, Blocks.AIR);
                BlockPos ground = helper.absolutePos(CENTER.below());
                helper.assertTrue(Math.abs(item.getStageProgress(stages.get(i)) - i / 5F) < 0.01, "Wrong model");
                item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stages.get(i),
                        new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
                helper.assertTrue(helper.getBlockState(CENTER) == item.getBlock().getStateDefinition()
                        .getPossibleStates().get(i), "Placed " + helper.getBlockState(CENTER));
            }
        }
        helper.assertBlockNotPresent(Blocks.AIR, CENTER);
        helper.assertTrue(BlocksAS.CELESTIAL_CRYSTAL_CLUSTER.get().defaultBlockState()
                .getValue(BlockCelestialCrystalCluster.STAGE) == 0, "Clusters start small");
        helper.succeed();
    }
}
