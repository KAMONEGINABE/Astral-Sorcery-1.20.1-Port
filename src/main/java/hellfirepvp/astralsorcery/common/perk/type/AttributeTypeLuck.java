package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeLuck
extends VanillaAttributeType {
    private static final UUID LUCK_ADD_ID = UUID.fromString("84e42c15-06be-453d-a2ea-f241ddce3645");
    private static final UUID LUCK_ADD_MULTIPLY_ID = UUID.fromString("91e42c15-06be-453d-a2ea-f241ddce3645");
    private static final UUID LUCK_STACK_MULTIPLY_ID = UUID.fromString("2de42c15-06be-453d-a2ea-f241ddce3645");

    public AttributeTypeLuck() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_LUCK);
    }

    @Override
    public String getDescription() {
        return "Perk Luck";
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.LUCK;
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> LUCK_ADD_ID;
            case ADDED_MULTIPLY -> LUCK_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> LUCK_STACK_MULTIPLY_ID;
        };
    }
}
