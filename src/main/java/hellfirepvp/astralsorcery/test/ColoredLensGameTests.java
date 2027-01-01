package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.item.lens.ItemColoredLens.LensColor;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tests for putting colored lenses on lens and prism blocks and getting them back.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class ColoredLensGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = PLATFORM)
    public void testLensGivesColoredLensBack(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.LENS.get());
        BlockEntityLens lens = (BlockEntityLens) helper.getBlockEntity(CENTER);
        lens.setLensColor(LensColor.FIRE);

        Player player = survivalPlayer(helper);
        sneakClick(helper, player);
        helper.assertTrue(lens.getLensColor() == null, "Lens should have lost its color");
        helper.assertTrue(player.getMainHandItem().is(coloredLens("fire")), "Colored lens should be in the hand");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testBrokenLensDropsColoredLens(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.LENS.get());
        ((BlockEntityLens) helper.getBlockEntity(CENTER)).setLensColor(LensColor.FIRE);
        helper.destroyBlock(CENTER);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(coloredLens("fire"), CENTER, 2.0));
    }

    @GameTest(template = PLATFORM)
    public void testPrismSwapsAndGivesColoredLensBack(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.PRISM.get());
        BlockEntityPrism prism = (BlockEntityPrism) helper.getBlockEntity(CENTER);
        prism.setLensColor(LensColor.FIRE);

        Player player = survivalPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(coloredLens("growth")));
        click(helper, player);
        helper.assertTrue(prism.getLensColor() == LensColor.GROWTH, "Prism should hold the new lens");
        helper.assertTrue(player.getInventory().countItem(coloredLens("fire")) == 1, "Old lens should be returned");
        helper.assertTrue(player.getInventory().countItem(coloredLens("growth")) == 0, "New lens should be used up");

        player.getInventory().clearContent();
        sneakClick(helper, player);
        helper.assertTrue(prism.getLensColor() == null, "Prism should have lost its lens");
        helper.assertTrue(player.getMainHandItem().is(coloredLens("growth")), "Colored lens should be in the hand");
        helper.succeed();
    }

    /** The mock player of the test helper is in creative mode, which does not use up items. */
    private static Player survivalPlayer(GameTestHelper helper) {
        Player player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        return player;
    }

    private static void sneakClick(GameTestHelper helper, Player player) {
        player.setShiftKeyDown(true);
        click(helper, player);
        player.setShiftKeyDown(false);
    }

    private static void click(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(CENTER);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        if (!helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        }
    }

    private static Item coloredLens(String color) {
        return ForgeRegistries.ITEMS.getValue(AstralSorcery.key("colored_lens_" + color));
    }
}
