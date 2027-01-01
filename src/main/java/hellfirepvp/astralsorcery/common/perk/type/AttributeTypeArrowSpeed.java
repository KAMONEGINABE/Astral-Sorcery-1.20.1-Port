package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypeArrowSpeed
extends PerkAttributeType {
    public AttributeTypeArrowSpeed() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_PROJ_SPEED, true);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(this::onArrowFire);
    }

    private void onArrowFire(EntityJoinLevelEvent event) {
        Arrow arrow;
        Entity shooter;
        if (event.getEntity() instanceof Arrow && (shooter = (arrow = (Arrow)event.getEntity()).getOwner()) instanceof Player) {
            Player player = (Player) shooter;
            LogicalSide side = getSide(player);
            if (!hasTypeApplied(player, side)) {
                return;
            }
                        float mul = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, ResearchHelper.getProgress(player, side), this, 1.0f);
            mul = AttributeEvent.postProcessModded(player, this, mul);
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(mul));
        }
    }
}
