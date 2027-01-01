package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalCalculations;
import hellfirepvp.astralsorcery.common.crystal.CrystalProperty;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Tests for the attributes of crystals and what is made from them, and for the crystal tools.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class CrystalGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = PLATFORM)
    public void testAttributesImproveTools(GameTestHelper helper) {
        ItemStack plain = new ItemStack(ItemsAS.CRYSTAL_PICKAXE.get());
        ItemStack best = withToolAttributes(ItemsAS.CRYSTAL_PICKAXE.get());
        BlockState stone = Blocks.STONE.defaultBlockState();
        helper.assertTrue(plain.getMaxDamage() == 16192, "Base durability is " + plain.getMaxDamage());
        helper.assertTrue(best.getMaxDamage() > plain.getMaxDamage(), "Attributes should add durability");
        helper.assertTrue(plain.getDestroySpeed(stone) == 4.5F, "Base speed is " + plain.getDestroySpeed(stone));
        helper.assertTrue(best.getDestroySpeed(stone) > 8F, "Best speed is " + best.getDestroySpeed(stone));
        helper.assertTrue(best.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) == 1F,
                "A pickaxe shouldn't cut logs faster");
        helper.assertTrue(attackDamage(withToolAttributes(ItemsAS.CRYSTAL_SWORD.get()))
                > attackDamage(new ItemStack(ItemsAS.CRYSTAL_SWORD.get())), "Attributes should add damage");
        helper.assertTrue(!plain.isRepairable(), "Crystal tools can't be repaired");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testReadingAttributesKeepsStackUntouched(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemsAS.LENS_ITEM.get());
        helper.assertTrue(CrystalAttributes.getCrystalAttributes(stack) == null, "Should have no attributes");
        CrystalAttributes.storeNull(stack);
        helper.assertTrue(!stack.hasTag(), "Looking for attributes shouldn't add a tag, or stacks don't merge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testFocusedCollectorCollectsMore(GameTestHelper helper) {
        CrystalProperty focus = CrystalPropertiesAS.Properties.PROPERTY_CST_AEVITAS;
        CrystalAttributes attributes = CrystalAttributes.Builder.newBuilder(false).addProperty(focus, 2).build();
        double same = CrystalCalculations.getCollectorCrystalCollectionRate(attributes, ConstellationsAS.AEVITAS);
        double other = CrystalCalculations.getCollectorCrystalCollectionRate(attributes, ConstellationsAS.VICIO);
        helper.assertTrue(Math.abs(same - 1.6) < 0.001, "Rate for the same constellation is " + same);
        helper.assertTrue(other == 1.0, "Rate for another constellation is " + other);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testLensKeepsAttributes(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemsAS.LENS_ITEM.get());
        CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES.store(stack);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER);
        BlockState lens = BlocksAS.LENS.get().defaultBlockState();
        level.setBlockAndUpdate(pos, lens);
        lens.getBlock().setPlacedBy(level, pos, lens, null, stack);
        level.destroyBlock(pos, true);
        helper.succeedWhen(() -> {
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            helper.assertTrue(drops.size() == 1, "There should be one lens");
            helper.assertTrue(CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES.equals(
                    CrystalAttributes.getCrystalAttributes(drops.get(0).getItem())), "Lens lost its attributes");
        });
    }

    @GameTest(template = PLATFORM)
    public void testChiselSplitsDroppedCrystal(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemsAS.ATTUNED_ROCK_CRYSTAL.get());
        ItemsAS.ATTUNED_ROCK_CRYSTAL.get().setAttunedConstellation(stack, ConstellationsAS.AEVITAS);
        CrystalPropertiesAS.CREATIVE_LENS_ATTRIBUTES.store(stack);
        ServerLevel level = helper.getLevel();
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(CENTER));
        ItemEntity dropped = new ItemEntity(level, at.x, at.y, at.z, stack);
        Entity crystal = Objects.requireNonNull(stack.getItem().createEntity(level, dropped, stack));
        level.addFreshEntity(crystal);

        withPlayer(helper, new ItemStack(ItemsAS.CHISEL.get()), player -> {
            for (int i = 0; i < 200 && tiersOf(crystal) == 5; i++) {
                player.connection.handleInteract(ServerboundInteractPacket.createAttackPacket(crystal, false));
            }
        });
        helper.assertTrue(tiersOf(crystal) == 2, "3 of 5 tiers should break off, left: " + tiersOf(crystal));
        helper.succeedWhen(() -> {
            List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, crystal.getBoundingBox().inflate(3),
                    item -> item != crystal);
            helper.assertTrue(items.size() == 1, "There should be one splinter, but there are " + items.size());
            helper.assertTrue(items.get(0).getItem().is(ItemsAS.ROCK_CRYSTAL.get()), "Splinters aren't attuned");
        });
    }

    @GameTest(template = PLATFORM)
    public void testInfusedPickaxeScansInAirAndOnBlocks(GameTestHelper helper) {
        for (boolean onBlock : new boolean[] {false, true}) {
            ItemStack pickaxe = withToolAttributes(ItemsAS.INFUSED_CRYSTAL_PICKAXE.get());
            withPlayer(helper, pickaxe, player -> {
                if (onBlock) {
                    BlockPos pos = helper.absolutePos(CENTER.below());
                    player.gameMode.useItemOn(player, helper.getLevel(), pickaxe, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                } else {
                    player.gameMode.useItem(player, helper.getLevel(), pickaxe, InteractionHand.MAIN_HAND);
                }
                helper.assertTrue(player.getCooldowns().isOnCooldown(pickaxe.getItem()),
                        "It should have scanned, on a block: " + onBlock);
            });
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testInfusedAxeFellsTree(GameTestHelper helper) {
        for (int y = 2; y < 6; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.OAK_LOG);
        }
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        helper.setBlock(new BlockPos(5, 5, 5), leaves);
        helper.setBlock(new BlockPos(3, 5, 4), leaves);
        helper.setBlock(new BlockPos(5, 2, 4), Blocks.BIRCH_LOG);
        ItemStack axe = withToolAttributes(ItemsAS.INFUSED_CRYSTAL_AXE.get());
        withPlayer(helper, axe, player -> {
            player.gameMode.destroyBlock(helper.absolutePos(CENTER));
            helper.assertTrue(player.getCooldowns().isOnCooldown(axe.getItem()), "There should be a cooldown");
        });
        helper.assertBlockNotPresent(Blocks.OAK_LOG, new BlockPos(4, 2, 4));
        helper.assertBlockNotPresent(Blocks.OAK_LOG, new BlockPos(4, 5, 4));
        helper.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(5, 5, 5));
        helper.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(3, 5, 4));
        helper.assertBlockPresent(Blocks.BIRCH_LOG, new BlockPos(5, 2, 4));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testInfusedShovelDigsSameBlocks(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.SAND);
        helper.setBlock(CENTER.east(), Blocks.SAND);
        helper.setBlock(CENTER.west(), Blocks.DIRT);
        withPlayer(helper, withToolAttributes(ItemsAS.INFUSED_CRYSTAL_SHOVEL.get()),
                player -> player.gameMode.destroyBlock(helper.absolutePos(CENTER)));
        helper.assertBlockNotPresent(Blocks.SAND, CENTER);
        helper.assertBlockNotPresent(Blocks.SAND, CENTER.east());
        helper.assertBlockPresent(Blocks.DIRT, CENTER.west());
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testInfusedSwordStrikesAround(GameTestHelper helper) {
        Mob hit = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        Mob near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.offset(2, 0, 0));
        withPlayer(helper, withToolAttributes(ItemsAS.INFUSED_CRYSTAL_SWORD.get()), player -> player.attack(hit));
        helper.assertTrue(near.isDeadOrDying(), "The strike should kill what is near, left: " + near.getHealth());
        helper.succeed();
    }

    private static int tiersOf(Entity crystal) {
        CrystalAttributes attributes = CrystalAttributes.getCrystalAttributes(((ItemEntity) crystal).getItem());
        return attributes == null ? 0 : attributes.getTotalTierLevel();
    }

    private static ItemStack withToolAttributes(Item item) {
        ItemStack stack = new ItemStack(item);
        CrystalPropertiesAS.CREATIVE_CRYSTAL_TOOL_ATTRIBUTES.store(stack);
        return stack;
    }

    private static double attackDamage(ItemStack stack) {
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).iterator().next()
                .getAmount();
    }

    /** Runs the action with a player next to the center, who has a real connection unlike a fake player. */
    private static void withPlayer(GameTestHelper helper, ItemStack held, Consumer<ServerPlayer> action) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "crystal-test"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        try {
            player.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, player);
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.north())));
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            action.accept(player);
        } finally {
            channel.close();
        }
    }
}
