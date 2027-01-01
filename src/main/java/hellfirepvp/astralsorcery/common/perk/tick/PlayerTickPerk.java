package hellfirepvp.astralsorcery.common.perk.tick;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

public interface PlayerTickPerk {
    public void onPlayerTick(Player var1, LogicalSide var2);
}
