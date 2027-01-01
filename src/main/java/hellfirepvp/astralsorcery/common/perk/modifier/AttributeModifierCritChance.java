package hellfirepvp.astralsorcery.common.perk.modifier;

import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class AttributeModifierCritChance
extends PerkAttributeModifier {
    public AttributeModifierCritChance(PerkAttributeType type, ModifierType mode, float value) {
        super(type, mode, value);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public String getLocalizedAttributeValue() {
        String str = super.getLocalizedAttributeValue();
        if (getMode() == ModifierType.ADDITION) {
            str = str + "%";
        }
        return str;
    }
}
