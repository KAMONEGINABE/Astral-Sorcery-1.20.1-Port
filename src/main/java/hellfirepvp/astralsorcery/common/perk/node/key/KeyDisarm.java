package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyDisarm
extends KeyPerk {
    private static final float defaultDropChance = 0.05f;
    public static final Config CONFIG = new Config("key.disarm");

    public KeyDisarm(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.HIGH, this::onAttack);
    }

    private void onAttack(LivingHurtEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        DamageSource source = event.getSource();
        if (source.getEntity() != null && source.getEntity() instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) source.getEntity(), side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            float chance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT, CONFIG.dropChance.get().floatValue());
            float currentChance = Mth.clamp((float)chance, 0.0f, 1.0f);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                LivingEntity attacked;
                ItemStack stack;
                if (rand.nextFloat() >= currentChance || (stack = (attacked = event.getEntity()).getItemBySlot(slot)).isEmpty()) continue;
                attacked.setItemSlot(slot, ItemStack.EMPTY);
                ItemUtils.dropItemNaturally(attacked.level(), attacked.getX(), attacked.getY(), attacked.getZ(), stack);
                break;
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue dropChance;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.dropChance = cfgBuilder.comment("Defines the chance (in percent) per hit to make the attacked entity drop its armor.").defineInRange("dropChance", (double)0.05f, 0.0, 1.0);
        }
    }
}
