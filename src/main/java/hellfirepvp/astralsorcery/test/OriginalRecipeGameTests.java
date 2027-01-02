package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crafting.recipe.BlockTransmutation;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.item.ItemResonator;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.RecipeSerializersAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Tests that the recipes of the original mod load and can be crafted.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class OriginalRecipeGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos ALTAR = new BlockPos(4, 2, 4);
    private static final int ORIGINAL_ALTAR_RECIPES = 117;

    @GameTest(template = PLATFORM)
    public void testAllAltarRecipesLoad(GameTestHelper helper) {
        List<SimpleAltarRecipe> recipes = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.ALTAR.get());
        helper.assertTrue(recipes.size() == ORIGINAL_ALTAR_RECIPES, "Loaded " + recipes.size() + " altar recipes");
        for (SimpleAltarRecipe recipe : recipes) {
            helper.assertTrue(!recipe.getOutput().isEmpty(), recipe.getId() + " has no result");
            for (Ingredient input : recipe.getIngredients()) {
                helper.assertTrue(input == Ingredient.EMPTY || isObtainable(input),
                        recipe.getId() + " asks for something that doesn't exist: " + input.toJson());
            }
            recipe.getRelayInputs().forEach(input -> helper.assertTrue(isObtainable(input.getIngredient()),
                    recipe.getId() + " asks for a relay input that doesn't exist: " + input.getIngredient().toJson()));

            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            RecipeSerializersAS.ALTAR.get().toNetwork(buf, recipe);
            SimpleAltarRecipe received = RecipeSerializersAS.ALTAR.get().fromNetwork(recipe.getId(), buf);
            helper.assertTrue(received != null && buf.readableBytes() == 0
                            && received.getClass() == recipe.getClass()
                            && received.getAltarType() == recipe.getAltarType()
                            && received.getRelayInputs().size() == recipe.getRelayInputs().size()
                            && ItemStack.matches(received.getOutputForRender(List.of()),
                                    recipe.getOutputForRender(List.of())),
                    recipe.getId() + " changes when sent to the client");
            buf.release();
        }
        helper.succeed();
    }

    private static boolean isObtainable(Ingredient ingredient) {
        // Forge fills in a barrier for empty tags
        return Arrays.stream(ingredient.getItems()).anyMatch(stack -> !stack.isEmpty() && !stack.is(Items.BARRIER));
    }

    @GameTest(template = PLATFORM)
    public void testBlockTransmutations(GameTestHelper helper) {
        List<BlockTransmutation> recipes = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.BLOCK_TRANSMUTATION.get());
        helper.assertTrue(recipes.size() == 10, "Loaded " + recipes.size() + " transmutations");
        for (BlockTransmutation recipe : recipes) {
            helper.assertTrue(!recipe.getInputDisplay().isEmpty(), recipe.getId() + " has no input");
        }
        helper.assertTrue(recipes.stream().anyMatch(recipe ->
                        recipe.matchesInput(Blocks.DEEPSLATE_IRON_ORE.defaultBlockState())
                                && recipe.getOutputState().is(BlocksAS.STARMETAL_ORE.get())),
                "All iron ores turn into starmetal");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testWandStartsCraft(GameTestHelper helper) {
        ServerPlayer player = makeCrafter(helper);
        BlockEntityAltar altar = placeAltar(helper, BlockAltar.AltarType.DISCOVERY);
        SimpleAltarRecipe recipe = getRecipe(helper, "wand");
        fillGrid(altar, recipe);
        int starlight = altar.getAltarType().getStarlightCapacity();

        altar.setStoredStarlight(0);
        altar.onWandInteract(player);
        helper.assertTrue(!altar.isCrafting(), "Needs starlight");
        altar.setStoredStarlight(starlight);
        helper.assertTrue(!altar.isCrafting(), "Does not start on its own");
        altar.onWandInteract(player);
        helper.assertTrue(altar.isCrafting(), "The wand starts the craft");

        helper.onEachTick(() -> altar.setStoredStarlight(starlight));
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(ItemsAS.WAND.get(), ALTAR.above(), 2);
            helper.assertTrue(!altar.isCrafting(), "Finished");
            for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
                helper.assertTrue(altar.getInventory().getStackInSlot(slot).isEmpty(), "Inputs are used up");
            }
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testAltarUpgrade(GameTestHelper helper) {
        ServerPlayer player = makeCrafter(helper);
        BlockEntityAltar altar = placeAltar(helper, BlockAltar.AltarType.DISCOVERY);
        fillGrid(altar, getRecipe(helper, "altar_attunement"));
        int starlight = altar.getAltarType().getStarlightCapacity();
        altar.setStoredStarlight(starlight);
        altar.onWandInteract(player);
        helper.onEachTick(() -> altar.setStoredStarlight(starlight));
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(ALTAR, BlockAltar.ALTAR_TYPE, BlockAltar.AltarType.ATTUNEMENT);
            helper.assertItemEntityNotPresent(ItemsAS.ALTAR_ATTUNEMENT_ITEM.get(), ALTAR.above(), 3);
        });
    }

    /** The craft waits until each relay holds what it asks for. */
    @GameTest(template = PLATFORM, timeoutTicks = 900)
    public void testRelayInputs(GameTestHelper helper) {
        ServerPlayer player = makeCrafter(helper);
        BlockEntityAltar altar = placeAltar(helper, BlockAltar.AltarType.RADIANCE);
        SimpleAltarRecipe recipe = getRecipe(helper, "mantle_bootes");
        fillGrid(altar, recipe);
        for (int x : new int[] {1, 7}) {
            for (int z : new int[] {1, 7}) {
                helper.setBlock(new BlockPos(x, ALTAR.getY(), z), BlocksAS.SPECTRAL_RELAY.get());
            }
        }
        int starlight = altar.getAltarType().getStarlightCapacity();
        altar.setStoredStarlight(starlight);
        altar.onWandInteract(player);
        helper.assertTrue(!altar.isCrafting(), "Needs the focus constellation");
        ItemStack focus = new ItemStack(ItemsAS.ATTUNED_ROCK_CRYSTAL.get());
        ItemsAS.ATTUNED_ROCK_CRYSTAL.get().setAttunedConstellation(focus, ConstellationsAS.BOOTES);
        altar.setFocusItem(focus);
        altar.onWandInteract(player);
        helper.assertTrue(altar.isCrafting(), "Starts with the focus");

        helper.onEachTick(() -> altar.setStoredStarlight(starlight));
        helper.runAfterDelay(300, () -> {
            ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
            helper.assertTrue(craft != null && craft.getState() == ActiveSimpleAltarRecipe.CraftState.WAITING
                    && craft.getFocusStacks().size() == 1, "Waits for the first relay");
            helper.onEachTick(() -> {
                if (altar.getActiveRecipe() == null) return;
                altar.getActiveRecipe().getFocusStacks().forEach(stack -> {
                    BlockEntitySpectralRelay relay = altar.getRelay(stack.getRealPosition());
                    if (relay != null && relay.getHeldItem().isEmpty()) {
                        relay.setHeldItem(recipe.getRelayInputs().get(stack.getStackIndex())
                                .getIngredient().getItems()[0].copy());
                    }
                });
            });
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(ItemsAS.MANTLE_BOOTES.get(), ALTAR.above(), 3);
            for (BlockPos pos : altar.findNearbyRelays()) {
                BlockEntitySpectralRelay relay = altar.getRelay(pos);
                helper.assertTrue(relay != null && relay.getHeldItem().isEmpty(), "Relay inputs are used up");
            }
        });
    }

    /** Altars placed with an earlier version must not lose their contents. */
    @GameTest(template = PLATFORM)
    public void testOldAltarInventoryIsKept(GameTestHelper helper) {
        BlockEntityAltar altar = placeAltar(helper, BlockAltar.AltarType.DISCOVERY);
        altar.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
        altar.getInventory().setStackInSlot(8, new ItemStack(Items.BREAD));
        CompoundTag tag = new CompoundTag();
        altar.writeCustomNBT(tag);
        tag.putInt("starlightCapacity", 1000);
        altar.readCustomNBT(tag);
        helper.assertTrue(altar.getInventory().getStackInSlot(6).is(Items.APPLE), "First slot");
        helper.assertTrue(altar.getInventory().getStackInSlot(18).is(Items.BREAD), "Last slot");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testResonatorUpgrade(GameTestHelper helper) {
        ItemStack upgraded = getRecipe(helper, "resonator_upgrade_domic").getOutput();
        helper.assertTrue(ItemResonator.getSelectedUpgrade(upgraded) == ItemResonator.ResonatorUpgrade.AREA_SIZE
                        && ItemResonator.hasUpgrade(upgraded, ItemResonator.ResonatorUpgrade.AREA_SIZE),
                "The recipe unlocks the upgrade");
        ItemStack old = new ItemStack(ItemsAS.RESONATOR.get());
        old.getOrCreateTag().putIntArray("upgrades", new int[] {1});
        helper.assertTrue(ItemResonator.hasUpgrade(old, ItemResonator.ResonatorUpgrade.FLUID_FIELDS), "Old upgrade");
        ItemResonator.applyUpgrade(old, ItemResonator.ResonatorUpgrade.AREA_SIZE);
        helper.assertTrue(ItemResonator.hasUpgrade(old, ItemResonator.ResonatorUpgrade.FLUID_FIELDS)
                && ItemResonator.hasUpgrade(old, ItemResonator.ResonatorUpgrade.AREA_SIZE), "Both upgrades");
        helper.succeed();
    }

    /** A player who has not come far enough can only look for starlight. */
    @GameTest(template = PLATFORM)
    public void testResonatorNeedsProgress(GameTestHelper helper) {
        ItemStack resonator = new ItemStack(ItemsAS.RESONATOR.get());
        ItemResonator.applyUpgrade(resonator, ItemResonator.ResonatorUpgrade.FLUID_FIELDS);
        ItemResonator.applyUpgrade(resonator, ItemResonator.ResonatorUpgrade.AREA_SIZE);
        Player player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "resonator"));
        PlayerProgress progress = PlayerProgressHelper.getProgressOrThrow(player);
        helper.assertTrue(ItemResonator.getActiveUpgrade(player, resonator) == ItemResonator.ResonatorUpgrade.STARLIGHT
                && !ItemResonator.cycleUpgrade(player, resonator), "Nothing to switch to yet");
        progress.setTierReached(ProgressionTier.ATTUNEMENT);
        helper.assertTrue(ItemResonator.getActiveUpgrade(player, resonator) == ItemResonator.ResonatorUpgrade.AREA_SIZE,
                "Areas can be shown from attunement on");
        helper.assertTrue(ItemResonator.cycleUpgrade(player, resonator) && ItemResonator.cycleUpgrade(player, resonator)
                && ItemResonator.getActiveUpgrade(player, resonator) == ItemResonator.ResonatorUpgrade.AREA_SIZE,
                "Liquids have to be skipped");
        progress.setTierReached(ProgressionTier.TRAIT_CRAFT);
        ItemResonator.cycleUpgrade(player, resonator);
        ItemResonator.cycleUpgrade(player, resonator);
        helper.assertTrue(ItemResonator.getActiveUpgrade(player, resonator) == ItemResonator.ResonatorUpgrade.FLUID_FIELDS,
                "Liquids can be shown later");
        helper.succeed();
    }

    /** The second upgrade is added to the first one. */
    @GameTest(template = PLATFORM)
    public void testCraftKeepsItemData(GameTestHelper helper) {
        BlockEntityAltar altar = placeAltar(helper, BlockAltar.AltarType.RADIANCE);
        SimpleAltarRecipe recipe = getRecipe(helper, "resonator_upgrade_ichosic");
        fillGrid(altar, recipe);
        ItemStack domic = getRecipe(helper, "resonator_upgrade_domic").getOutput();
        domic.setHoverName(Component.literal("Mine"));
        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            if (altar.getInventory().getStackInSlot(slot).is(ItemsAS.RESONATOR.get())) {
                altar.getInventory().setStackInSlot(slot, domic);
            }
        }
        ItemStack result = recipe.getOutputs(altar).get(0);
        for (ItemResonator.ResonatorUpgrade upgrade : ItemResonator.ResonatorUpgrade.values()) {
            helper.assertTrue(ItemResonator.hasUpgrade(result, upgrade), upgrade + " missing: " + result.getTag());
        }
        helper.assertTrue(result.getHoverName().getString().equals("Mine"), "The name is kept");
        helper.succeed();
    }

    private static ServerPlayer makeCrafter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "crafter"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        // The altar looks its player up in the player list, which only takes players with an open connection
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        PlayerProgressHelper.getProgress(player).setTierReached(ProgressionTier.values()[
                ProgressionTier.values().length - 1]);
        return player;
    }

    private static BlockEntityAltar placeAltar(GameTestHelper helper, BlockAltar.AltarType type) {
        helper.setBlock(ALTAR, BlocksAS.ALTAR.get().defaultBlockState().setValue(BlockAltar.ALTAR_TYPE, type));
        BlockEntityAltar altar = (BlockEntityAltar) helper.getBlockEntity(ALTAR);
        PatternBlockArray structure = altar.getRequiredStructure();
        if (structure != null) {
            structure.placeInWorld(helper.getLevel(), helper.absolutePos(ALTAR));
        }
        return altar;
    }

    private static SimpleAltarRecipe getRecipe(GameTestHelper helper, String name) {
        return (SimpleAltarRecipe) helper.getLevel().getRecipeManager()
                .byKey(AstralSorcery.key("altar/" + name)).orElseThrow();
    }

    private static void fillGrid(BlockEntityAltar altar, SimpleAltarRecipe recipe) {
        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            Ingredient input = recipe.getIngredients().get(slot);
            if (input != Ingredient.EMPTY) {
                altar.getInventory().setStackInSlot(slot, input.getItems()[0].copy());
            }
        }
    }
}
