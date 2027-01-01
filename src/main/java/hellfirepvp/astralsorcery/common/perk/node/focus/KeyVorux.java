package hellfirepvp.astralsorcery.common.perk.node.focus;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyVorux
extends FocusPerk {
    public KeyVorux(ResourceLocation name, float x, float y) {
        super(name, ConstellationsAS.VORUX, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(this::onExpGain);
    }

    public void onExpGain(AttributeEvent.PostProcessModded ev) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        if (ev.getType().equals(PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP) && (prog = ResearchHelper.getProgress(player = ev.getPlayer(), side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            ev.setValue(0.0);
        }
    }
}
