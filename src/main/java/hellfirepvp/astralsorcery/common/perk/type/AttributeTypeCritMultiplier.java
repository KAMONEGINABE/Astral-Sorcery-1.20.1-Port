package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypeCritMultiplier
extends PerkAttributeType {
    public AttributeTypeCritMultiplier() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_CRIT_MULTIPLIER, true);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(EventPriority.LOWEST, this::onArrowCrit);
        eventBus.addListener(EventPriority.LOWEST, this::onHitCrit);
    }

    private void onArrowCrit(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Arrow) {
            Arrow arrow = (Arrow)event.getEntity();
            if (!arrow.isCritArrow()) {
                return;
            }
            Entity shooter = arrow.getOwner();
            if (shooter instanceof Player) {
                Player player = (Player) shooter;
                LogicalSide side = getSide(player);
                if (!hasTypeApplied(player, side)) {
                    return;
                }
                float dmgMod = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 1.0f);
                dmgMod = AttributeEvent.postProcessModded(player, this, dmgMod);
                arrow.setBaseDamage(arrow.getBaseDamage() * (double)dmgMod);
            }
        }
    }

    private void onHitCrit(CriticalHitEvent event) {
        LogicalSide side;
        if (!event.isVanillaCritical() && event.getResult() != Event.Result.ALLOW) {
            return;
        }
        Player player = event.getEntity();
        if (!hasTypeApplied(player, side = getSide(player))) {
            return;
        }
        float dmgMod = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 1.0f);
        dmgMod = AttributeEvent.postProcessModded(player, this, dmgMod);
        event.setDamageModifier(event.getDamageModifier() * dmgMod);
    }
}
