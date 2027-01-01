package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.entity.EntityObservatoryHelper;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope.TelescopeRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The telescope and the observatory as blocks. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class TelescopeGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static void placeAtCenter(GameTestHelper helper, Player player, Block block) {
        ItemStack stack = new ItemStack(block);
        BlockPos ground = helper.absolutePos(CENTER.below());
        stack.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
    }

    @GameTest(template = PLATFORM)
    public void testTelescopeIsTwoBlocksTall(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            placeAtCenter(helper, player, BlocksAS.TELESCOPE.get());
            helper.assertBlockPresent(BlocksAS.TELESCOPE.get(), CENTER);
            helper.assertBlockPresent(BlocksAS.STRUCTURAL.get(), CENTER.above());
            helper.getLevel().destroyBlock(helper.absolutePos(CENTER.above()), true);
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.assertItemEntityCountIs(BlocksAS.TELESCOPE.get().asItem(), CENTER, 3, 1);

            helper.setBlock(CENTER.above(), Blocks.STONE);
            placeAtCenter(helper, player, BlocksAS.TELESCOPE.get());
            helper.assertBlockPresent(Blocks.AIR, CENTER);
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testTelescopeKeepsRotation(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.TELESCOPE.get());
        if (!(helper.getBlockEntity(CENTER) instanceof BlockEntityTelescope telescope)) {
            helper.fail("Expected a telescope");
            return;
        }
        telescope.setRotation(telescope.getRotation().nextCounterClockwise());
        helper.assertTrue(telescope.getRotation() == TelescopeRotation.N_W, "North west is before north");
        BlockEntityTelescope copy = new BlockEntityTelescope(CENTER, telescope.getBlockState());
        copy.load(telescope.getUpdateTag());
        helper.assertTrue(copy.getRotation() == TelescopeRotation.N_W, "Clients have to know the rotation");
        helper.assertTrue(copy.getRotation().nextClockwise() == TelescopeRotation.N, "North is after north west");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testObservatoryTurnsWithPlayer(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            helper.setBlock(CENTER.above(3), Blocks.STONE);
            placeAtCenter(helper, player, BlocksAS.OBSERVATORY.get());
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.setBlock(CENTER.above(3), Blocks.AIR);
            placeAtCenter(helper, player, BlocksAS.OBSERVATORY.get());
            helper.assertBlockPresent(BlocksAS.OBSERVATORY.get(), CENTER);
        });
        helper.runAfterDelay(20, () -> CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            if (!(helper.getBlockEntity(CENTER) instanceof BlockEntityObservatory observatory)) {
                helper.fail("Expected an observatory");
                return;
            }
            EntityObservatoryHelper seat = observatory.findHelper();
            if (seat == null) {
                helper.fail("Expected a seat");
                return;
            }
            helper.assertTrue(seat.getObservatory() == observatory, "The seat has to know its observatory");
            player.startRiding(seat, true); // There is no sky light in the test world
            player.yBodyRot = 90F;
            player.yBodyRotO = 90F;
            seat.tick();
            helper.assertTrue(observatory.getYaw(1F) == 90F, "The observatory has to turn with the player");
            player.stopRiding();
            seat.tick();
            helper.assertTrue(observatory.getYaw(0F) == 90F, "The observatory has to stay as it was left");
            helper.destroyBlock(CENTER);
            seat.tick();
            helper.assertFalse(seat.isAlive(), "The seat has to vanish with the observatory");
            helper.succeed();
        }));
    }
}
