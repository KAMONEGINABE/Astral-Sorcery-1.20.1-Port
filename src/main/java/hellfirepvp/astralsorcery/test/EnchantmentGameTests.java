package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.config.registry.AmuletEnchantmentRegistry;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.lib.EnchantmentsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class EnchantmentGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    /** Books put the enchantments on fitting items, and on no others. */
    @GameTest(template = PLATFORM)
    public void testBooksInAnvil(GameTestHelper helper) {
        Enchantment heat = EnchantmentsAS.SCORCHING_HEAT.get();
        Enchantment nightVision = EnchantmentsAS.NIGHT_VISION.get();
        check(helper, heat, Items.DIAMOND_PICKAXE, true);
        check(helper, heat, ItemsAS.CRYSTAL_PICKAXE.get(), true);
        check(helper, heat, Items.DIAMOND_SWORD, false);
        check(helper, nightVision, Items.DIAMOND_HELMET, true);
        check(helper, nightVision, Items.DIAMOND_BOOTS, false);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, Enchantment enchantment, Item item, boolean works) {
        Player player = helper.makeMockSurvivalPlayer();
        player.giveExperienceLevels(50);
        AnvilMenu menu = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.NULL);
        menu.getSlot(0).set(new ItemStack(item));
        menu.getSlot(1).set(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, 1)));
        ItemStack result = menu.getSlot(2).getItem();
        helper.assertTrue((result.getEnchantmentLevel(enchantment) == 1) == works,
                enchantment.getDescriptionId() + " on " + item + " gave " + result);
    }

    @GameTest(template = PLATFORM)
    public void testNoDropModifierClouds(GameTestHelper helper) {
        helper.assertFalse(spawnCloud(helper, EffectsAS.EFFECT_DROP_MODIFIER.get()), "Should leave no cloud");
        helper.assertTrue(spawnCloud(helper, MobEffects.REGENERATION), "Other clouds should stay");
        helper.succeed();
    }

    private static boolean spawnCloud(GameTestHelper helper, MobEffect effect) {
        Vec3 pos = helper.absoluteVec(new BlockPos(4, 3, 4).getCenter());
        AreaEffectCloud cloud = new AreaEffectCloud(helper.getLevel(), pos.x, pos.y, pos.z);
        cloud.addEffect(new MobEffectInstance(effect, 100));
        boolean added = helper.getLevel().addFreshEntity(cloud);
        cloud.discard();
        return added;
    }

    /** Silk touch is as rare as it gets, and protection as common. */
    @GameTest(template = PLATFORM)
    public static void amuletsRarelyRollRareEnchantments(GameTestHelper helper) {
        int common = 0;
        int rare = 0;
        for (int i = 0; i < 20000; i++) {
            Enchantment rolled = AmuletEnchantmentRegistry.getRandomEnchant();
            helper.assertTrue(rolled != null && !rolled.isCurse(), "Amulets must not roll curses");
            if (rolled == Enchantments.ALL_DAMAGE_PROTECTION) common++;
            if (rolled == Enchantments.SILK_TOUCH) rare++;
        }
        helper.assertTrue(common > rare * 4, "Expected 10 times as much protection as silk touch, but got "
                + common + " and " + rare);
        helper.succeed();
    }
}
