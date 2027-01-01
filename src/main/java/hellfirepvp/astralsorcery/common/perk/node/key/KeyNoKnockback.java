package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyNoKnockback
extends KeyPerk {
    public KeyNoKnockback(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(this::onKnockback);
    }

    private void onKnockback(LivingKnockBackEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        LivingEntity attacked = event.getEntity();
        if (attacked instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) attacked, side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            event.setCanceled(true);
        }
    }
}
