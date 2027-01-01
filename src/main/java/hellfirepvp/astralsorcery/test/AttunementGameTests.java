package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.block.tile.BlockAttunementAltar;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttuneCrystalRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunePlayerRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActiveCrystalAttunementRecipe;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperInvulnerability;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedCrystalBase;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Objects;

/** Tests for the attunement altar. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class AttunementGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = PLATFORM)
    public void testCrystalGetsConstellationThenTrait(GameTestHelper helper) {
        BlockEntityAttunementAltar altar = place(helper);
        ItemStack stack = new ItemStack(ItemsAS.CELESTIAL_CRYSTAL.get());
        CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES.store(stack);
        ItemEntity crystal = drop(helper, stack);
        helper.assertFalse(AttuneCrystalRecipe.isApplicableCrystal(crystal, ConstellationsAS.GELU),
                "Crystals need a constellation before they can get a trait");

        attune(altar, crystal, ConstellationsAS.AEVITAS);
        helper.assertTrue(crystal.getItem().is(ItemsAS.ATTUNED_CELESTIAL_CRYSTAL.get()), "The crystal should be attuned");
        helper.assertTrue(CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES.equals(
                CrystalAttributes.getCrystalAttributes(crystal.getItem())), "The attributes should stay");
        helper.assertFalse(AttuneCrystalRecipe.isApplicableCrystal(crystal, ConstellationsAS.VICIO),
                "Crystals can't be attuned twice");

        attune(altar, crystal, ConstellationsAS.GELU);
        ItemAttunedCrystalBase item = ItemsAS.ATTUNED_CELESTIAL_CRYSTAL.get();
        helper.assertTrue(item.getAttunedConstellation(crystal.getItem()) == ConstellationsAS.AEVITAS, "Constellation");
        helper.assertTrue(item.getTraitConstellation(crystal.getItem()) == ConstellationsAS.GELU, "Trait");
        helper.assertFalse(AttuneCrystalRecipe.isApplicableCrystal(crystal, ConstellationsAS.GELU), "Only one trait");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testOnlyWorthyPlayersAreAttuned(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            IConstellation bright = ConstellationsAS.AEVITAS;
            PlayerProgress progress = Objects.requireNonNull(PlayerProgressHelper.getProgress(player));
            helper.assertFalse(AttunePlayerRecipe.isEligiblePlayer(player, bright), "Knows nothing yet");
            ResearchManager.grantTier(player, ProgressionTier.ATTUNEMENT);
            helper.assertFalse(AttunePlayerRecipe.isEligiblePlayer(player, bright), "Doesn't know the constellation");
            progress.discoverConstellation(bright.getRegistryName());
            progress.discoverConstellation(ConstellationsAS.LUCERNA.getRegistryName());
            helper.assertTrue(AttunePlayerRecipe.isEligiblePlayer(player, bright), "Should be allowed");
            helper.assertFalse(AttunePlayerRecipe.isEligiblePlayer(player, ConstellationsAS.LUCERNA), "Dim one");
            player.setShiftKeyDown(true);
            helper.assertFalse(AttunePlayerRecipe.isEligiblePlayer(player, bright), "Sneaking players stop it");
            player.setShiftKeyDown(false);
            progress.setAttunedConstellation(ConstellationsAS.VICIO.getRegistryName());
            helper.assertFalse(AttunePlayerRecipe.isEligiblePlayer(player, bright), "Attuned already");
        });
        helper.succeed();
    }

    /** Players who leave while they are protected must not stay invulnerable forever. */
    @GameTest(template = PLATFORM)
    public void testInvulnerabilityEndsOnLogout(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            EventHelperInvulnerability.makeInvulnerable(player);
            helper.assertTrue(player.isInvulnerable(), "Should be protected");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
            helper.assertFalse(player.isInvulnerable(), "Should end before the player is saved");
        });
        helper.succeed();
    }

    /** The altar needs free space next to it, as it is larger than one block. */
    @GameTest(template = PLATFORM)
    public void testNeedsSpace(GameTestHelper helper) {
        BlockAttunementAltar altar = BlocksAS.ATTUNEMENT_ALTAR.get();
        ItemStack stack = new ItemStack(altar);
        BlockPos floor = helper.absolutePos(CENTER.below());
        BlockPlaceContext context = new BlockPlaceContext(helper.getLevel(), null, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false));
        helper.assertTrue(altar.canPlaceAt(context), "There is enough space");
        helper.setBlock(CENTER.offset(1, 1, -1), Blocks.STONE);
        helper.assertFalse(altar.canPlaceAt(context), "A block is in the way");
        helper.succeed();
    }

    private static BlockEntityAttunementAltar place(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.ATTUNEMENT_ALTAR.get());
        return (BlockEntityAttunementAltar) Objects.requireNonNull(helper.getBlockEntity(CENTER));
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        Vec3 pos = Vec3.atCenterOf(helper.absolutePos(CENTER.above()));
        ItemEntity dropped = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
        ItemEntity crystal = (ItemEntity) Objects.requireNonNull(
                stack.getItem().createEntity(helper.getLevel(), dropped, stack));
        helper.getLevel().addFreshEntity(crystal);
        return crystal;
    }

    private static void attune(BlockEntityAttunementAltar altar, ItemEntity crystal, IConstellation constellation) {
        ActiveCrystalAttunementRecipe recipe = new ActiveCrystalAttunementRecipe(new AttuneCrystalRecipe(),
                constellation, crystal.getId());
        while (!recipe.isFinished(altar)) {
            recipe.tick(LogicalSide.SERVER, altar);
        }
        recipe.finishRecipe(altar);
    }
}
