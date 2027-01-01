package hellfirepvp.astralsorcery.common.perk.type;

import net.minecraft.tags.DamageTypeTags;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypeProjectileAttackDamage
extends PerkAttributeType {
    public AttributeTypeProjectileAttackDamage() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_PROJ_DAMAGE, true);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(EventPriority.LOW, this::onProjectileDamage);
    }

    private void onProjectileDamage(LivingHurtEvent event) {
        DamageSource source;
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) && (source = event.getSource()).getEntity() != null && source.getEntity() instanceof Player) {
            LogicalSide side;
            Player player = (Player) source.getEntity();
            if (!hasTypeApplied(player, side = getSide(player))) {
                return;
            }
            float amt = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, event.getAmount());
            amt = AttributeEvent.postProcessModded(player, this, amt);
            event.setAmount(amt);
        }
    }
}
