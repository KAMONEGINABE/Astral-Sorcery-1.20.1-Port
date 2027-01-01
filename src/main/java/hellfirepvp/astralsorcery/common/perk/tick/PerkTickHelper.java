package hellfirepvp.astralsorcery.common.perk.tick;

import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.util.tick.ITickHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

import java.util.EnumSet;

public class PerkTickHelper
implements ITickHandler {
    public static final PerkTickHelper INSTANCE = new PerkTickHelper();

    private PerkTickHelper() {
    }

    public void tick(TickEvent.Type type, Object ... context) {
        Player ticked = (Player) context[0];
        LogicalSide side = (LogicalSide)context[1];
        PlayerProgress prog = ResearchHelper.getProgress(ticked, side);
        if (prog.isValid()) {
            PlayerPerkData perkData = prog.getPerkData();
            for (AbstractPerk perk : perkData.getEffectGrantingPerks()) {
                if (!(perk instanceof PlayerTickPerk)) continue;
                ((PlayerTickPerk)(perk)).onPlayerTick(ticked, side);
            }
        }
    }

    public EnumSet<TickEvent.Type> getHandledTypes() {
        return EnumSet.of(TickEvent.Type.PLAYER);
    }

    public boolean canFire(TickEvent.Phase phase) {
        return phase == TickEvent.Phase.END;
    }

    public String getName() {
        return "PlayerPerkHandler";
    }
}
