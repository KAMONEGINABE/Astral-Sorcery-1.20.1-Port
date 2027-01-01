package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.constellation.DrawnConstellation;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.engraving.EngravedStarMap;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.perk.DynamicModifierHelper;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Tests for the refraction table and what its engraved glass does. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class RefractionTableGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    /** Parchment has to end up as parchment to draw on, and not as the item to enchant. */
    @GameTest(template = PLATFORM)
    public void testParchmentAndGlassCanBeEngraved(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.REFRACTION_TABLE.get());
        BlockEntityRefractionTable table = (BlockEntityRefractionTable) Objects.requireNonNull(
                helper.getBlockEntity(CENTER));
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack parchment = new ItemStack(ItemsAS.PARCHMENT.get(), 40);
        use(helper, player, parchment);
        helper.assertTrue(table.getParchmentCount() == 40 && parchment.isEmpty(), "All of the parchment should be in it");
        ItemStack more = new ItemStack(ItemsAS.PARCHMENT.get(), 40);
        use(helper, player, more);
        helper.assertTrue(table.getParchmentCount() == 64 && more.getCount() == 16, "Only 64 fit");
        use(helper, player, new ItemStack(ItemsAS.INFUSED_GLASS.get()));
        helper.assertTrue(table.hasUnengravedGlass(), "The glass should be in it");

        table.engraveGlass(draw(ConstellationsAS.AEVITAS, ConstellationsAS.DISCIDIA, ConstellationsAS.EVORSIO));
        helper.assertTrue(table.getParchmentCount() == 63, "Engraving uses a parchment");
        helper.assertFalse(table.hasUnengravedGlass(), "The glass should be engraved");

        player.setShiftKeyDown(true);
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(table.getInputStack().isEmpty() && !table.getGlassStack().isEmpty(), "Parchment goes first");
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(table.getGlassStack().isEmpty(), "Then the glass");
        helper.succeed();
    }

    /** Every constellation has its effect, and not only the first one. */
    @GameTest(template = PLATFORM)
    public void testAllConstellationsHaveAnEffect(GameTestHelper helper) {
        EngravedStarMap map = EngravedStarMap.buildStarMap(helper.getLevel(),
                draw(ConstellationsAS.DISCIDIA, ConstellationsAS.AEVITAS, ConstellationsAS.HOROLOGIUM));
        ItemStack sword = map.applyEffects(new ItemStack(Items.DIAMOND_SWORD));
        helper.assertTrue(sword.getEnchantmentLevel(Enchantments.SHARPNESS) >= 3, "Discidia");
        helper.assertTrue(sword.getEnchantmentLevel(Enchantments.MENDING) == 1, "Aevitas");
        helper.assertTrue(sword.getEnchantmentLevel(Enchantments.MOB_LOOTING) >= 3, "Horologium");
        helper.assertTrue(DynamicModifierHelper.getStaticModifiers(sword).size() == 3, "Attack damage, life leech and cooldown");
        helper.assertFalse(map.canAffect(new ItemStack(Items.STICK)), "Does nothing for sticks");

        ItemStack book = map.applyEffects(new ItemStack(Items.BOOK));
        helper.assertTrue(book.is(Items.ENCHANTED_BOOK), "Books become enchanted ones");
        EngravedStarMap other = EngravedStarMap.buildStarMap(helper.getLevel(), draw(ConstellationsAS.EVORSIO));
        helper.assertTrue(other.canAffect(book), "Enchanted books can get more enchantments");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testPotionsKeepTheirOwnEffect(GameTestHelper helper) {
        EngravedStarMap map = EngravedStarMap.buildStarMap(helper.getLevel(),
                draw(ConstellationsAS.DISCIDIA, ConstellationsAS.AEVITAS));
        ItemStack potion = map.applyEffects(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER_BREATHING));
        for (MobEffect effect : List.of(MobEffects.WATER_BREATHING, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION)) {
            helper.assertTrue(PotionUtils.getMobEffects(potion).stream().filter(e -> e.getEffect() == effect).count() == 1,
                    "Should be there once: " + effect.getDescriptionId());
        }
        helper.succeed();
    }

    private static void use(GameTestHelper helper, Player player, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos pos = helper.absolutePos(CENTER);
        helper.getLevel().getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static List<DrawnConstellation> draw(IConstellation... constellations) {
        return Arrays.stream(constellations).map(cst -> new DrawnConstellation(new Point(30, 30), cst)).toList();
    }
}
