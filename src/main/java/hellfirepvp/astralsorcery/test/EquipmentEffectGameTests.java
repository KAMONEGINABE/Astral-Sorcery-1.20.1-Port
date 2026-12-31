package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleConfig;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.enchantment.amulet.AmuletEnchantment;
import hellfirepvp.astralsorcery.common.enchantment.amulet.AmuletEnchantmentHelper;
import hellfirepvp.astralsorcery.common.enchantment.dynamic.DynamicEnchantmentType;
import hellfirepvp.astralsorcery.common.item.ItemEnchantmentAmulet;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Tests for the effects of worn mantles and amulets.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class EquipmentEffectGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    /** Reading a value of an unregistered config throws and disconnects the wearer of the mantle. */
    @GameTest(template = PLATFORM)
    public void testMantleConfigsAreLoaded(GameTestHelper helper) {
        helper.assertTrue(MantleConfig.SPEC.isLoaded(), "Mantle config should be loaded");
        for (MantleEffect.Config config : MantleConfig.CONFIGS) {
            helper.assertTrue(config.enabled.get(), "Mantle effects are enabled by default");
        }
        helper.succeed();
    }

    /** An amulet gets its enchantments in the first inventory it is in, and keeps them. */
    @GameTest(template = PLATFORM)
    public void testAmuletRollsEnchantmentsOnce(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack amulet = new ItemStack(ItemsAS.ENCHANTMENT_AMULET.get());
        amulet.inventoryTick(helper.getLevel(), player, 0, false);
        helper.assertTrue(!ItemEnchantmentAmulet.getAmuletEnchantments(amulet).isEmpty(),
                "Amulet should get enchantments in an inventory");

        ItemStack rolled = amulet.copy();
        for (int i = 0; i < 20; i++) {
            amulet.inventoryTick(helper.getLevel(), player, 0, false);
        }
        helper.assertTrue(ItemStack.matches(rolled, amulet), "Amulet enchantments must not change");
        helper.succeed();
    }

    /** The bonus has to reach already enchanted items, and the lookup used for attack damage. */
    @GameTest(template = PLATFORM)
    public void testAmuletBoostsEnchantedSword(GameTestHelper helper) {
        ItemStack amulet = new ItemStack(ItemsAS.ENCHANTMENT_AMULET.get());
        ItemEnchantmentAmulet.setAmuletEnchantments(amulet, List.of(
                new AmuletEnchantment(DynamicEnchantmentType.ADD_TO_EXISTING_SPECIFIC, Enchantments.SHARPNESS, 2)));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 1);

        ServerPlayer player = joinPlayer(helper);
        try {
            player.setItemSlot(EquipmentSlot.OFFHAND, amulet);
            player.setItemSlot(EquipmentSlot.MAINHAND, sword);
            AmuletEnchantmentHelper.applyAmuletOwner(sword, player);

            helper.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword) == 3,
                    "Sharpness 1 should count as 3");
            // sharpness adds 0.5 damage per level, plus 0.5
            float bonus = EnchantmentHelper.getDamageBonus(sword, MobType.UNDEFINED);
            helper.assertTrue(bonus == 2.0F, "Damage bonus should be that of sharpness 3, was " + bonus);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /** Loot tables have to see enchantments that only the amulet provides. */
    @GameTest(template = PLATFORM)
    public void testAmuletSilkTouchAffectsDrops(GameTestHelper helper) {
        ItemStack amulet = new ItemStack(ItemsAS.ENCHANTMENT_AMULET.get());
        ItemEnchantmentAmulet.setAmuletEnchantments(amulet, List.of(
                new AmuletEnchantment(DynamicEnchantmentType.ADD_TO_SPECIFIC, Enchantments.SILK_TOUCH, 1)));
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);

        ServerPlayer player = joinPlayer(helper);
        try {
            player.setItemSlot(EquipmentSlot.OFFHAND, amulet);
            player.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
            AmuletEnchantmentHelper.applyAmuletOwner(pickaxe, player);

            List<ItemStack> drops = Block.getDrops(Blocks.STONE.defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(BlockPos.ZERO), null, player, pickaxe);
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(Items.STONE),
                    "Silk touch should drop stone, was " + drops);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /** Tools look up their wearer in the player list, so a plain mock player is not enough. */
    private static ServerPlayer joinPlayer(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "amulet-test"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
    }
}
