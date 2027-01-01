package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypeChargeMaximum
extends PerkAttributeType {
    public AttributeTypeChargeMaximum() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_ALIGNMENT_CHARGE_MAXIMUM);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(this::onAttributePostProcess);
    }

    @Override
    public void onApply(Player player, LogicalSide side, ModifierSource source) {
        super.onApply(player, side, source);
        AlignmentChargeHandler.INSTANCE.updateMaximum(player, side);
    }

    @Override
    public void onRemove(Player player, LogicalSide side, boolean removedCompletely, ModifierSource source) {
        super.onRemove(player, side, removedCompletely, source);
        AlignmentChargeHandler.INSTANCE.updateMaximum(player, side);
    }

    private void onAttributePostProcess(AttributeEvent.PostProcessModded processEvent) {
        if (processEvent.getType() instanceof AttributeTypeChargeMaximum && processEvent.getValue() < 0.0) {
            processEvent.setValue(0.0);
        }
    }
}
