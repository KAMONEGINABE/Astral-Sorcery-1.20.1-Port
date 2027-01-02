package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.container.ContainerTome;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.data.research.ResearchProgression;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class TomeGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final ResourceLocation ARMARA = AstralSorcery.key("armara");
    private static final ResourceLocation VICIO = AstralSorcery.key("vicio");
    private static final BlockPos POS = new BlockPos(4, 2, 4);

    private static ItemStack paper(ResourceLocation constellation) {
        ItemStack paper = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
        if (constellation != null) {
            ItemConstellationPaper.setConstellation(paper, constellation);
        }
        return paper;
    }

    @GameTest(template = PLATFORM)
    public void testTomeKeepsPapers(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.TOME.get()), player -> {
            PlayerProgress progress = ResearchHelper.getProgress(player);
            player.getInventory().setItem(9, paper(ARMARA));
            player.getInventory().setItem(10, paper(VICIO));
            player.getInventory().setItem(11, paper(null));
            player.getInventory().setItem(12, new ItemStack(Items.STICK));
            ContainerTome menu = new ContainerTome(1, player.getInventory(), 0);
            for (int slot = 0; slot < 4; slot++) {
                menu.clicked(slot, 0, ClickType.QUICK_MOVE, player);
            }
            helper.assertTrue(progress.getStoredConstellationPapers().equals(List.of(ARMARA, VICIO)),
                    "Stored: " + progress.getStoredConstellationPapers());
            helper.assertTrue(player.getInventory().countItem(ItemsAS.CONSTELLATION_PAPER.get()) == 1, "Empty paper stays");
            menu.clicked(27, 0, ClickType.PICKUP, player);
            menu.clicked(27, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(player.getInventory().getItem(0).is(ItemsAS.TOME.get()), "The tome must stay");

            PlayerProgress loaded = new PlayerProgress();
            loaded.readFromNBT(progress.writeToNBT());
            helper.assertTrue(loaded.getStoredConstellationPapers().equals(List.of(ARMARA, VICIO)), "Must be saved");
            loaded.readFromNBT(progress.writeKnowledge());
            helper.assertTrue(loaded.getStoredConstellationPapers().isEmpty(), "Scrolls must not copy papers");

            menu = new ContainerTome(2, player.getInventory(), 0);
            menu.clicked(36, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(progress.getStoredConstellationPapers().equals(List.of(VICIO)),
                    "Left: " + progress.getStoredConstellationPapers());
            helper.assertTrue(player.getInventory().countItem(ItemsAS.CONSTELLATION_PAPER.get()) == 2, "Taken out");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testTomeCanBePutOnLectern(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.LECTERN);
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.TOME.get()), player -> {
            BlockPos pos = helper.absolutePos(POS);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
            helper.assertBlockProperty(POS, LecternBlock.HAS_BOOK, true);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Must be on the lectern");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testDispenserEmptiesAndFillsBucket(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(POS);
        dispenser.setItem(0, new ItemStack(ItemsAS.BUCKET_LIQUID_STARLIGHT.get()));
        helper.setBlock(POS.west(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(6, () -> {
            helper.assertBlockPresent(BlocksAS.FLUID_LIQUID_STARLIGHT.get(), POS.above());
            helper.assertTrue(dispenser.getItem(0).is(Items.BUCKET), "Left: " + dispenser.getItem(0));
            helper.setBlock(POS.above(), Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testNewPlayersGetOneTome(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            ResearchManager.onPlayerLogin(player);
            ResearchManager.onPlayerLogin(player);
            int tomes = player.getInventory().countItem(ItemsAS.TOME.get());
            helper.assertTrue(tomes == 1, "Tomes: " + tomes);
            PlayerProgress progress = ResearchHelper.getProgress(player);
            helper.assertTrue(progress.hasResearch(ResearchProgression.DISCOVERY), "Must know the first research");
            PlayerProgress loaded = new PlayerProgress();
            loaded.readFromNBT(progress.writeToNBT());
            helper.assertTrue(loaded.didReceiveTome(), "Must be saved");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testNewTierTellsWhatWasLearned(GameTestHelper helper) {
        PlayerProgress progress = new PlayerProgress();
        ResearchManager.grantEligibleProgressions(progress);
        progress.setTierReached(ProgressionTier.ATTUNEMENT);
        List<ResearchProgression> gained = ResearchManager.grantEligibleProgressions(progress);
        helper.assertTrue(gained.equals(List.of(ResearchProgression.BASIC_CRAFT, ResearchProgression.ATTUNEMENT)),
                "Gained: " + gained);
        helper.assertTrue(ResearchManager.grantEligibleProgressions(progress).isEmpty(), "Only once");
        helper.succeed();
    }
}
