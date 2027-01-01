package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.block.tile.BlockGateway;
import hellfirepvp.astralsorcery.common.data.world.GatewayHandler;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.GameRulesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.network.play.client.PktGatewayTeleport;
import hellfirepvp.astralsorcery.common.network.play.client.PktRevokeGatewayAccess;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import hellfirepvp.astralsorcery.common.util.PlayerReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Celestial gateways: their network, their lock and the journey between them. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class GatewayGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static BlockEntityGateway place(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        if (helper.getBlockState(CENTER.below()).isAir()) {
            helper.setBlock(CENTER.below(), Blocks.STONE);
        }
        helper.setBlock(CENTER, BlocksAS.GATEWAY.get());
        BlocksAS.GATEWAY.get().setPlacedBy(helper.getLevel(), helper.absolutePos(CENTER),
                helper.getBlockState(CENTER), player, stack);
        return get(helper);
    }

    private static BlockEntityGateway get(GameTestHelper helper) {
        if (helper.getBlockEntity(CENTER) instanceof BlockEntityGateway gateway) {
            return gateway;
        }
        throw new IllegalStateException("Expected a gateway");
    }

    /** The test world has no light, so the gateway would find no sky. */
    private static void tickBelowSky(GameTestHelper helper, BlockEntityGateway gateway) {
        ServerLevel level = helper.getLevel();
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRulesAS.IGNORE_SKYLIGHT_CHECK_RULE);
        rule.set(true, level.getServer());
        gateway.tick();
        rule.set(false, level.getServer());
    }

    private static InteractionResult click(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(CENTER);
        return helper.getBlockState(CENTER).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest(template = PLATFORM)
    public void testGatewayJoinsNetwork(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(CENTER);
            GatewayHandler network = GatewayHandler.get(level.getServer());
            ItemStack stack = new ItemStack(BlocksAS.GATEWAY.get());
            stack.setHoverName(Component.literal("Home"));
            BlockGateway.setColor(stack, DyeColor.LIME);

            BlockEntityGateway gateway = place(helper, player, stack);
            tickBelowSky(helper, gateway);
            helper.assertTrue(network.getGateway(level.dimension(), pos) == null, "Needs its structure");

            helper.setBlock(CENTER, Blocks.AIR);
            StructuresAS.getGateway().placeInWorld(level, pos);
            gateway = place(helper, player, stack);
            tickBelowSky(helper, gateway);
            GatewayNode node = network.getGateway(level.dimension(), pos);
            helper.assertTrue(node != null, "Is part of the network");
            helper.assertTrue(node != null && node.color() == DyeColor.LIME && node.name() != null
                    && "Home".equals(node.name().getString()), "Its name and color are known");
            helper.assertTrue(node != null && node.owner() != null && node.owner().isPlayer(player),
                    "Its owner is known");
            helper.assertTrue(GatewayHandler.load(network.save(new CompoundTag()))
                    .getGateway(level.dimension(), pos) != null, "Is saved");

            gateway.setRemoved();
            helper.assertTrue(network.getGateway(level.dimension(), pos) != null, "Stays when it is unloaded");
            gateway.clearRemoved();

            List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), level, pos, gateway);
            helper.assertTrue(drops.size() == 1 && BlockGateway.getColor(drops.get(0)) == DyeColor.LIME
                    && "Home".equals(drops.get(0).getHoverName().getString()), "Drops keep name and color");

            helper.setBlock(CENTER, Blocks.AIR);
            helper.assertTrue(network.getGateway(level.dimension(), pos) == null, "Leaves when it is removed");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testLockedGateway(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.AQUAMARINE.get()), player -> {
            BlockEntityGateway gateway = place(helper, player, ItemStack.EMPTY);
            PlayerReference guest = new PlayerReference(new UUID(1, 2), Component.literal("Guest"));
            BlockPos pos = helper.absolutePos(CENTER);

            helper.assertTrue(click(helper, player).consumesAction(), "The owner locks it");
            helper.assertTrue(gateway.isLocked() && player.getMainHandItem().isEmpty(), "Takes the aquamarine");
            helper.assertTrue(gateway.addAllowedUser(guest), "Players can get access");
            helper.assertFalse(gateway.addAllowedUser(guest), "But only once");

            player.setPos(Vec3.atBottomCenterOf(pos));
            PktRevokeGatewayAccess.revoke(player, guest.getPlayerUUID());
            helper.assertTrue(gateway.getAllowedUsers().isEmpty(), "The owner takes the access");

            gateway.setOwner(guest);
            helper.assertFalse(click(helper, player).consumesAction(), "Others can't unlock it");
            helper.assertTrue(helper.getBlockState(CENTER).getDestroyProgress(player, helper.getLevel(), pos) <= 0,
                    "Others can't break it");
            helper.setBlock(CENTER.below(), Blocks.AIR);
            helper.assertBlockPresent(BlocksAS.GATEWAY.get(), CENTER);

            gateway.setOwner(PlayerReference.of(player));
            helper.assertTrue(helper.getBlockState(CENTER).getDestroyProgress(player, helper.getLevel(), pos) > 0,
                    "The owner can break it");
            helper.assertTrue(click(helper, player).consumesAction() && !gateway.isLocked(), "The owner unlocks it");
            helper.assertTrue(player.getInventory().contains(new ItemStack(ItemsAS.AQUAMARINE.get())),
                    "Returns the aquamarine");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testGatewayJourney(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(CENTER);
            BlockPos target = pos.above(7);
            StructuresAS.getGateway().placeInWorld(level, pos);
            BlockEntityGateway gateway = place(helper, player, ItemStack.EMPTY);
            tickBelowSky(helper, gateway);
            player.setPos(Vec3.atBottomCenterOf(pos));

            GatewayHandler network = GatewayHandler.get(level.getServer());
            helper.assertFalse(PktGatewayTeleport.teleport(player, level.dimension(), target), "Not in the network");
            PlayerReference other = new PlayerReference(new UUID(1, 2), Component.literal("Other"));
            network.updateGateway(level.dimension(), new GatewayNode(target, null, null, true, other, Map.of()));
            helper.assertFalse(PktGatewayTeleport.teleport(player, level.dimension(), target), "Locked by others");

            GatewayNode open = new GatewayNode(target, null, null, true, other, Map.of(3, PlayerReference.of(player)));
            network.updateGateway(level.dimension(), open);
            helper.assertFalse(PktGatewayTeleport.teleport(player, level.dimension(), target), "Isn't there anymore");
            helper.assertTrue(network.getGateway(level.dimension(), target) == null, "And is forgotten");

            level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(target, BlocksAS.GATEWAY.get().defaultBlockState());
            network.updateGateway(level.dimension(), open);
            helper.assertTrue(PktGatewayTeleport.teleport(player, level.dimension(), target), "Players with access travel");
            helper.assertTrue(player.blockPosition().equals(target), "Arrives on the gateway");
            helper.assertFalse(PktGatewayTeleport.teleport(player, level.dimension(), pos), "Needs a complete gateway");

            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(target.below(), Blocks.AIR.defaultBlockState());
            helper.setBlock(CENTER, Blocks.AIR);
        });
        helper.succeed();
    }
}
