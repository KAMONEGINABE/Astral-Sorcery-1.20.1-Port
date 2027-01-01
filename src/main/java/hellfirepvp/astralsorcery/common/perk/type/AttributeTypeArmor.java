package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeArmor
extends VanillaAttributeType {
    private static final UUID ARMOR_ADD_ID = UUID.fromString("92AAF3D7-D1CD-44CD-A721-7975FBFDB763");
    private static final UUID ARMOR_ADD_MULTIPLY_ID = UUID.fromString("92AAF3D7-C4CD-44CD-A721-7975FBFDB763");
    private static final UUID ARMOR_STACK_MULTIPLY_ID = UUID.fromString("92AAF3D7-FF4D-44CD-A721-7975FBFDB763");

    public AttributeTypeArmor() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_ARMOR);
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.ARMOR;
    }

    @Override
    public String getDescription() {
        return "Perk Armor";
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> ARMOR_ADD_ID;
            case ADDED_MULTIPLY -> ARMOR_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> ARMOR_STACK_MULTIPLY_ID;
        };
    }
}
