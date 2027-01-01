package hellfirepvp.astralsorcery.common.perk.source;

import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import java.util.Collection;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

public interface AttributeModifierProvider {
    public Collection<PerkAttributeModifier> getModifiers(Player var1, LogicalSide var2, boolean var3);
}
