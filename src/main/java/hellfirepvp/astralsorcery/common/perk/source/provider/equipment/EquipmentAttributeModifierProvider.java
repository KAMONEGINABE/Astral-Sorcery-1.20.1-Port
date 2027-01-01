package hellfirepvp.astralsorcery.common.perk.source.provider.equipment;

import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.AttributeModifierProvider;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;

public interface EquipmentAttributeModifierProvider
extends AttributeModifierProvider {
    @Override
    default Collection<PerkAttributeModifier> getModifiers(Player player, LogicalSide side, boolean ignoreRequirements) {
        return Collections.emptyList();
    }

    public Collection<PerkAttributeModifier> getModifiers(ItemStack var1, Player var2, LogicalSide var3, boolean var4);
}
