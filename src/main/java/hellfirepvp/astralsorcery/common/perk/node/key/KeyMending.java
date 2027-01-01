package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

public class KeyMending
extends KeyPerk
implements PlayerTickPerk {
    private static final int defaultChanceToRepair = 800;
    private static final int defaultChargeCost = 60;
    public static final Config CONFIG = new Config("key.mending");

    public KeyMending(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        if (side.isServer()) {
            int repairChance = CONFIG.chanceToRepair.get();
            repairChance = (int)((float)repairChance / PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, ResearchHelper.getProgress(player, side), PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT));
            repairChance = Math.max(repairChance, 1);
            for (ItemStack armor : player.getArmorSlots()) {
                if (rand.nextInt(repairChance) != 0 || armor.isEmpty() || !armor.isDamageableItem() || !armor.isDamaged() || !AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false)) continue;
                armor.setDamageValue(armor.getDamageValue() - 1);
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.IntValue chanceToRepair;
        private ForgeConfigSpec.IntValue chargeCost;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.chanceToRepair = cfgBuilder.comment("Sets the chance (Random.nextInt(chance) == 0) to try to see if a piece of armor on the player that is damageable and damaged can be repaired; the lower the more likely.").defineInRange("chanceToRepair", 800, 5, Integer.MAX_VALUE);
            this.chargeCost = cfgBuilder.comment("Defines the amount of starlight charge consumed per restored durability point.").defineInRange("chargeCost", 60, 1, 500);
        }
    }
}
