package hellfirepvp.astralsorcery.common.perk.type;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import java.util.Locale;

public class AttributeTypeAllElementalResist
extends PerkAttributeType {
    public AttributeTypeAllElementalResist() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_ALL_ELEMENTAL_RESIST, true);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(this::onDamageTaken);
    }

    private void onDamageTaken(LivingHurtEvent event) {
        LogicalSide side;
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getEntity();
        if (!hasTypeApplied(player, side = getSide(player))) {
            return;
        }
        DamageSource ds = event.getSource();
        if (isMaybeElementalDamage(ds)) {
            float multiplier = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 1.0f);
            multiplier -= 1.0f;
            multiplier = AttributeEvent.postProcessModded(player, this, multiplier);
            multiplier = 1.0f - Mth.clamp((float)multiplier, 0.0f, 1.0f);
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    private boolean isMaybeElementalDamage(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
            return true;
        }
        String key = source.getMsgId();
        if (key == null) {
            return false;
        }
        return (key = key.toLowerCase(Locale.ROOT)).contains("fire") || key.contains("heat") || key.contains("lightning") || key.contains("cold") || key.contains("freez") || key.contains("discharg") || key.contains("electr") || key.contains("froze") || key.contains("ice");
    }
}
