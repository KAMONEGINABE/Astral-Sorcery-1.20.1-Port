package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.modifier.AttributeModifierCritChance;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypeCritChance
extends PerkAttributeType {
    public AttributeTypeCritChance() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_CRIT_CHANCE);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(EventPriority.HIGH, this::onArrowCrit);
        eventBus.addListener(EventPriority.LOW, this::onHitCrit);
    }

    @Override
    @Nonnull
    public PerkAttributeModifier createModifier(float modifier, ModifierType mode) {
        return new AttributeModifierCritChance(this, mode, modifier);
    }

    private void onArrowCrit(EntityJoinLevelEvent event) {
        Arrow arrow;
        Entity shooter;
        if (event.getEntity() instanceof Arrow && (shooter = (arrow = (Arrow)event.getEntity()).getOwner()) instanceof Player) {
            Player player = (Player) shooter;
            LogicalSide side = getSide(player);
            if (!hasTypeApplied(player, side)) {
                return;
            }
            float critChance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 0.0f);
            critChance = AttributeEvent.postProcessModded(player, this, critChance);
            if (critChance / 100.0f >= rand.nextFloat()) {
                arrow.setCritArrow(true);
            }
        }
    }

    private void onHitCrit(CriticalHitEvent event) {
        LogicalSide side;
        if (event.isVanillaCritical() || event.getResult() == Event.Result.ALLOW) {
            return;
        }
        Player player = event.getEntity();
        if (!hasTypeApplied(player, side = getSide(player))) {
            return;
        }
        float critChance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 0.0f);
        critChance = AttributeEvent.postProcessModded(player, this, critChance);
        if (critChance / 100.0f >= rand.nextFloat()) {
            event.setResult(Event.Result.ALLOW);
        }
    }
}
