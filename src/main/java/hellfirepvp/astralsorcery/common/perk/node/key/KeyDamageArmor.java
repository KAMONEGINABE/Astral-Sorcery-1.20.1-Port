package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyDamageArmor
extends KeyPerk {
    private static final float defaultDamagePerArmor = 0.05f;
    public static final Config CONFIG = new Config("key.damage_armor");

    public KeyDamageArmor(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.LOW, this::onDamage);
    }

    private void onDamage(LivingHurtEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        LivingEntity attacked = event.getEntity();
        if (attacked instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) attacked, side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            int armorPieces = 0;
            for (ItemStack armor : player.getArmorSlots()) {
                if (armor.isEmpty()) continue;
                ++armorPieces;
            }
            if (armorPieces == 0) {
                return;
            }
            double dmgArmor = CONFIG.damagePerArmor.get();
            float dmg = event.getAmount();
            dmg = (float)((double)dmg * (dmgArmor * (double)armorPieces * (double)PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT)));
            event.setAmount(Math.max(event.getAmount() - dmg, 0.0f));
            int armorDmg = Mth.ceil((float)(dmg * 1.3f));
            for (ItemStack stack : player.getArmorSlots()) {
                stack.hurtAndBreak(armorDmg, player, pl -> pl.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue damagePerArmor;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.damagePerArmor = cfgBuilder.comment("Defines how much damage is dealt additionally to armor. This value gets multiplied by the amount of armorpieces the entity you're attacking wears.").defineInRange("damagePerArmor", (double)0.05f, (double)0.01f, (double)0.2f);
        }
    }
}
