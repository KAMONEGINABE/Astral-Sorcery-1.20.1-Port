package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.item.ItemEnchantmentAmulet;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.awt.Color;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Tests for item colors that are stored on the item.
 */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class ItemColorGameTests {

    /** An amulet gets its color in the first inventory it is in, and keeps it. */
    @GameTest(template = "astralgametests.platform")
    public void testAmuletKeepsItsColor(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack amulet = new ItemStack(ItemsAS.ENCHANTMENT_AMULET.get());
        helper.assertTrue(ItemEnchantmentAmulet.getAmuletColor(amulet).isEmpty(), "New amulets have no color yet");

        amulet.inventoryTick(helper.getLevel(), player, 0, false);
        Optional<Integer> color = ItemEnchantmentAmulet.getAmuletColor(amulet);
        helper.assertTrue(color.isPresent(), "Amulet should get a color in an inventory");

        for (int i = 0; i < 20; i++) {
            amulet.inventoryTick(helper.getLevel(), player, 0, false);
        }
        helper.assertTrue(color.equals(ItemEnchantmentAmulet.getAmuletColor(amulet)), "Amulet color must not change");
        helper.succeed();
    }

    /** Constellations are told apart by their color on papers, mantles and crystals. */
    @GameTest(template = "astralgametests.platform")
    public void testConstellationsHaveDistinctColors(GameTestHelper helper) {
        Set<Color> colors = new HashSet<>();
        for (IConstellation constellation : ConstellationRegistry.getAllConstellations()) {
            helper.assertTrue(colors.add(constellation.getConstellationColor()),
                    constellation.getSimpleName() + " shares its color with another constellation");
        }
        helper.succeed();
    }
}
