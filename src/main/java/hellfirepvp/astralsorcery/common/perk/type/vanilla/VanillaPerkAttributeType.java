package hellfirepvp.astralsorcery.common.perk.type.vanilla;

import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;

public interface VanillaPerkAttributeType {
    @Nonnull
    public Attribute getAttribute();

    public void refreshAttribute(Player var1);
}
