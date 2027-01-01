package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.modifier.AttributeModifierLifeLeech;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

public class AttributeTypeLifeLeech
extends PerkAttributeType {
    public AttributeTypeLifeLeech() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_ATTACK_LIFE_LEECH);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(EventPriority.LOWEST, this::onLeech);
    }

    @Override
    @Nonnull
    public PerkAttributeModifier createModifier(float modifier, ModifierType mode) {
        return new AttributeModifierLifeLeech(this, mode, modifier);
    }

    private void onLeech(LivingDamageEvent event) {
        Player player;
        LogicalSide side;
        DamageSource source = event.getSource();
        if (source.getEntity() != null && source.getEntity() instanceof Player && (side = getSide((player = (Player) source.getEntity()))).isServer() && hasTypeApplied(player, side)) {
            float leech;
            float leechPerc = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 0.0f);
            leechPerc /= 100.0f;
            if ((leechPerc = AttributeEvent.postProcessModded(player, this, leechPerc)) > 0.0f && (leech = event.getAmount() * leechPerc) > 0.0f) {
                player.heal(leech);
            }
        }
    }
}
