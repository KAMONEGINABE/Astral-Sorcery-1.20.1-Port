package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypePerkEffect
extends PerkAttributeType {
    public AttributeTypePerkEffect() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_PERK_EFFECT, true);
    }

    @Override
    public void onApply(Player player, LogicalSide side, ModifierSource source) {
        super.onApply(player, side, source);
        RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValues().stream().filter(t -> t instanceof VanillaAttributeType).forEach(t -> ((VanillaAttributeType)t).refreshAttribute(player));
    }

    @Override
    public void onRemove(Player player, LogicalSide side, boolean removedCompletely, ModifierSource source) {
        super.onRemove(player, side, removedCompletely, source);
        RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValues().stream().filter(t -> t instanceof VanillaAttributeType).forEach(t -> ((VanillaAttributeType)t).refreshAttribute(player));
    }
}
