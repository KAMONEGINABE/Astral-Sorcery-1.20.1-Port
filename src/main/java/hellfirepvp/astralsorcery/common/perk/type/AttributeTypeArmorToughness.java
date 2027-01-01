package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeArmorToughness
extends VanillaAttributeType {
    private static final UUID ARMOR_TOUGHNESS_ADD_ID = UUID.fromString("36DD43BF-0ACB-94AB-809B-D07F0FB060D5");
    private static final UUID ARMOR_TOUGHNESS_ADD_MULTIPLY_ID = UUID.fromString("36DD43BF-0ACB-40E4-809B-D07F0FB060D5");
    private static final UUID ARMOR_TOUGHNESS_STACK_MULTIPLY_ID = UUID.fromString("36DD43BF-0ACB-FF51-809B-D07F0FB060D5");

    public AttributeTypeArmorToughness() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_ARMOR_TOUGHNESS);
    }

    @Override
    public String getDescription() {
        return "Perk Armor Toughness";
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.ARMOR_TOUGHNESS;
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> ARMOR_TOUGHNESS_ADD_ID;
            case ADDED_MULTIPLY -> ARMOR_TOUGHNESS_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> ARMOR_TOUGHNESS_STACK_MULTIPLY_ID;
        };
    }
}
