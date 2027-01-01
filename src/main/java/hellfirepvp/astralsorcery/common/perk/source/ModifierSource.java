package hellfirepvp.astralsorcery.common.perk.source;

import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;

public interface ModifierSource {
    public boolean canApplySource(Player var1, LogicalSide var2);

    public void onRemove(Player var1, LogicalSide var2);

    public void onApply(Player var1, LogicalSide var2);

    public boolean isEqual(ModifierSource var1);

    public ResourceLocation getProviderName();
}
