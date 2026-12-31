package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInfusion;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInteraction;
import hellfirepvp.astralsorcery.common.crafting.recipe.WellLiquefaction;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityChalice;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.tile.BlockEntityWell;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Tests that the infuser, the lightwell and the chalice work like the ones of the original mod.
 */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class OriginalLiquidGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 4, 4);
    private static final BlockPos OTHER = new BlockPos(7, 4, 4);

    @GameTest(template = PLATFORM)
    public void testAllLiquidRecipesLoad(GameTestHelper helper) {
        List<LiquidInfusion> infusions = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.LIQUID_INFUSION.get());
        List<WellLiquefaction> liquefactions = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.WELL_LIQUEFACTION.get());
        List<LiquidInteraction> interactions = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.LIQUID_INTERACTION.get());
        helper.assertTrue(infusions.size() == 26, "Loaded " + infusions.size() + " infusions");
        helper.assertTrue(liquefactions.size() == 11, "Loaded " + liquefactions.size() + " lightwell recipes");
        helper.assertTrue(interactions.size() == 6, "Loaded " + interactions.size() + " interactions");
        for (LiquidInfusion recipe : infusions) {
            helper.assertTrue(recipe.getItemInput().getItems().length > 0
                    && !recipe.getItemInput().getItems()[0].is(Items.BARRIER), recipe.getId() + " has no input");
            assertSameWhenSent(helper, recipe);
        }
        for (WellLiquefaction recipe : liquefactions) {
            helper.assertTrue(recipe.getInputItem().getItems().length > 0
                    && !recipe.getInputItem().getItems()[0].is(Items.BARRIER), recipe.getId() + " has no input");
            assertSameWhenSent(helper, recipe);
        }
        for (LiquidInteraction recipe : interactions) {
            helper.assertTrue(!recipe.getOutputItem().isEmpty(), recipe.getId() + " has no result");
            assertSameWhenSent(helper, recipe);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 500)
    public void testInfusion(GameTestHelper helper) {
        ServerPlayer player = makeCrafter(helper);
        BlockEntityInfuser infuser = placeInfuser(helper);
        ItemStack sword = new ItemStack(ItemsAS.CRYSTAL_SWORD.get());
        sword.setHoverName(Component.literal("Mine"));
        infuser.setItemInput(sword);

        BlockPos corner = CENTER.offset(2, 1, 2);
        helper.setBlock(corner, Blocks.AIR);
        infuser.onWandInteract(player);
        helper.assertTrue(infuser.getActiveRecipe() == null, "Needs the structure");
        helper.setBlock(corner, BlocksAS.MARBLE_CHISELED.get());
        BlockPos pool = CENTER.offset(BlockEntityInfuser.LIQUID_OFFSETS.get(0));
        helper.setBlock(pool, Blocks.WATER);
        infuser.onWandInteract(player);
        helper.assertTrue(infuser.getActiveRecipe() == null, "Needs liquid starlight in every pool");
        helper.setBlock(pool, liquidStarlight());
        helper.assertTrue(infuser.getActiveRecipe() == null, "Does not start on its own");
        infuser.onWandInteract(player);
        helper.assertTrue(infuser.getActiveRecipe() != null, "The wand starts the infusion");

        CompoundTag saved = new CompoundTag();
        infuser.writeCustomNBT(saved);
        infuser.readCustomNBT(saved);
        helper.assertTrue(infuser.getActiveRecipe() != null, "Goes on after a reload");

        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getEntities(EntityType.ITEM, CENTER, 3).stream()
                    .anyMatch(item -> item.getItem().is(ItemsAS.INFUSED_CRYSTAL_SWORD.get())
                            && item.getItem().getHoverName().getString().equals("Mine")), "Drops the named result");
            helper.assertTrue(infuser.getActiveRecipe() == null && infuser.getItemInput().isEmpty(), "Finished");
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 500)
    public void testInfusionFromChalice(GameTestHelper helper) {
        ServerPlayer player = makeCrafter(helper);
        BlockEntityInfuser infuser = placeInfuser(helper);
        LiquidInfusion recipe = (LiquidInfusion) helper.getLevel().getRecipeManager()
                .byKey(AstralSorcery.key("infuser/diamond_ore")).orElseThrow();
        helper.assertTrue(recipe.acceptsChaliceInput(), "Accepts chalices");
        BlockEntityChalice chalice = placeChalice(helper, OTHER.above(), FluidsAS.LIQUID_STARLIGHT.get(), 20000);
        infuser.setItemInput(recipe.getItemInput().getItems()[0].copy());
        infuser.onWandInteract(player);
        helper.assertTrue(infuser.getActiveRecipe() != null
                && infuser.getActiveRecipe().getSupportingChalices().size() == 1, "Uses the chalice");
        helper.assertTrue(infuser.getActiveRecipe().getTotalCraftingTime() < recipe.getDuration(), "Is faster");
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(recipe.getOutput().getItem(), CENTER.above(), 3);
            helper.assertTrue(chalice.getTank().getFluidAmount() < 20000, "Drains the chalice");
            for (BlockPos offset : BlockEntityInfuser.LIQUID_OFFSETS) {
                helper.assertBlockPresent(liquidStarlight(), CENTER.offset(offset));
            }
        });
    }

    @GameTest(template = PLATFORM)
    public void testLightwell(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.WELL.get());
        BlockEntityWell well = (BlockEntityWell) helper.getBlockEntity(CENTER);
        well.setCatalyst(new ItemStack(ItemsAS.AQUAMARINE.get()));
        helper.onEachTick(() -> {
            if (well.getCatalyst().isEmpty()) {
                well.setCatalyst(new ItemStack(ItemsAS.AQUAMARINE.get()));
            }
            well.receiveStarlight(100, null);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(well.getTank().getFluidAmount() > 0
                    && well.getTank().getFluid().getFluid() == FluidsAS.LIQUID_STARLIGHT.get(),
                    "Makes liquid starlight: " + well.getTank().getFluid().getAmount());
            helper.assertTrue(well.getTank().fill(new FluidStack(FluidsAS.LIQUID_STARLIGHT.get(), 10),
                    IFluidHandler.FluidAction.SIMULATE) == 0, "Can't be filled");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testCoveredLightwellBreaksCatalyst(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.WELL.get());
        BlockEntityWell well = (BlockEntityWell) helper.getBlockEntity(CENTER);
        well.setCatalyst(new ItemStack(ItemsAS.AQUAMARINE.get()));
        helper.setBlock(CENTER.above(), Blocks.STONE);
        helper.succeedWhen(() -> helper.assertTrue(well.getCatalyst().isEmpty(), "The catalyst breaks"));
    }

    /** Wells placed with earlier versions stored their catalyst differently. */
    @GameTest(template = PLATFORM)
    public void testOldLightwellIsKept(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.WELL.get());
        BlockEntityWell well = (BlockEntityWell) helper.getBlockEntity(CENTER);
        CompoundTag old = new CompoundTag();
        old.put("catalyst", new ItemStack(ItemsAS.AQUAMARINE.get()).save(new CompoundTag()));
        well.readCustomNBT(old);
        helper.assertTrue(well.getCatalyst().is(ItemsAS.AQUAMARINE.get()), "The catalyst is kept");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testChaliceDrawsFromLightwell(GameTestHelper helper) {
        BlockEntityChalice chalice = placeChalice(helper, CENTER, FluidsAS.LIQUID_STARLIGHT.get(), 0);
        helper.setBlock(OTHER, BlocksAS.WELL.get());
        BlockEntityWell well = (BlockEntityWell) helper.getBlockEntity(OTHER);
        well.getTank().setFluid(FluidsAS.LIQUID_STARLIGHT.get());
        well.getTank().addAmount(1000);
        helper.succeedWhen(() -> helper.assertTrue(chalice.getTank().getFluidAmount() > 0
                && chalice.getTank().getFluidAmount() + well.getTank().getFluidAmount() == 1000,
                "Moves the liquid: " + chalice.getTank().getFluidAmount()));
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testChalicesInteract(GameTestHelper helper) {
        BlockEntityChalice first = placeChalice(helper, CENTER, Fluids.WATER, 1000);
        BlockEntityChalice second = placeChalice(helper, OTHER, FluidsAS.LIQUID_STARLIGHT.get(), 1000);
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(Items.ICE, CENTER, 5);
            helper.assertTrue(first.getTank().getFluidAmount() < 1000 && second.getTank().getFluidAmount() < 1000,
                    "Uses up the liquids");
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testPoweredChaliceDoesNothing(GameTestHelper helper) {
        BlockEntityChalice first = placeChalice(helper, CENTER, Fluids.WATER, 1000);
        BlockEntityChalice second = placeChalice(helper, OTHER, FluidsAS.LIQUID_STARLIGHT.get(), 1000);
        helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(first.getTank().getFluidAmount() == 1000 && second.getTank().getFluidAmount() == 1000,
                    "Redstone stops the interaction");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testCelestialCrystalForms(GameTestHelper helper) {
        encloseTest(helper);
        BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 0, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(CENTER, liquidStarlight());
        helper.spawnItem(ItemsAS.ROCK_CRYSTAL.get(), 4.5F, 4.2F, 4.5F);
        helper.spawnItem(ItemsAS.STARDUST.get(), 4.5F, 4.2F, 4.5F);
        helper.succeedWhen(() -> helper.assertBlockPresent(BlocksAS.CELESTIAL_CRYSTAL_CLUSTER.get(), CENTER));
    }

    private static <T extends Recipe<?>> void assertSameWhenSent(GameTestHelper helper, T recipe) {
        @SuppressWarnings("unchecked")
        RecipeSerializer<T> serializer = (RecipeSerializer<T>) recipe.getSerializer();
        FriendlyByteBuf first = new FriendlyByteBuf(Unpooled.buffer());
        serializer.toNetwork(first, recipe);
        FriendlyByteBuf second = new FriendlyByteBuf(Unpooled.buffer());
        T received = serializer.fromNetwork(recipe.getId(), new FriendlyByteBuf(first.duplicate()));
        helper.assertTrue(received != null, recipe.getId() + " can't be read by the client");
        serializer.toNetwork(second, received);
        helper.assertTrue(first.equals(second), recipe.getId() + " changes when sent to the client");
        first.release();
        second.release();
    }

    private static Block liquidStarlight() {
        return FluidsAS.LIQUID_STARLIGHT.get().defaultFluidState().createLegacyBlock().getBlock();
    }

    private static BlockEntityInfuser placeInfuser(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(CENTER);
        // Bottom to top, so that the liquids don't flow away
        StructuresAS.getInfuser().getContents().entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> entry.getKey().getY()))
                .forEach(entry -> helper.getLevel().setBlock(origin.offset(entry.getKey()), entry.getValue(), 2));
        for (BlockPos offset : BlockEntityInfuser.LIQUID_OFFSETS) {
            helper.setBlock(CENTER.offset(offset), liquidStarlight());
        }
        return (BlockEntityInfuser) helper.getBlockEntity(CENTER);
    }

    /** Keeps the chalices of tests next to each other apart. */
    private static void encloseTest(GameTestHelper helper) {
        int max = CENTER.getX() * 2;
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, max, max, max)) {
            if (pos.getX() == 0 || pos.getX() == max || pos.getZ() == 0 || pos.getZ() == max || pos.getY() == max) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    private static BlockEntityChalice placeChalice(GameTestHelper helper, BlockPos pos,
                                                   Fluid fluid, int amount) {
        encloseTest(helper);
        helper.setBlock(pos, BlocksAS.CHALICE.get());
        BlockEntityChalice chalice = (BlockEntityChalice) helper.getBlockEntity(pos);
        if (amount > 0) {
            chalice.getTank().fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
        }
        return chalice;
    }

    private static ServerPlayer makeCrafter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "infuser"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        // The infuser looks its player up in the player list, which only takes players with an open connection
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        PlayerProgressHelper.getProgress(player).setTierReached(ProgressionTier.CONSTELLATION_CRAFT);
        return player;
    }
}
