package hellfirepvp.astralsorcery.common.perk.source;

import hellfirepvp.astralsorcery.common.perk.PerkConverter;
import java.util.Collection;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

public interface AttributeConverterProvider {
    public Collection<PerkConverter> getConverters(Player var1, LogicalSide var2, boolean var3);
}
