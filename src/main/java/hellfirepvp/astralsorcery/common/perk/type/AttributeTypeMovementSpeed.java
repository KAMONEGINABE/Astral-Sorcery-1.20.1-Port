package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeMovementSpeed
extends VanillaAttributeType {
    private static final UUID MOVE_SPEED_ADD_ID = UUID.fromString("0E769034-8C58-48A1-88ED-1908F602E127");
    private static final UUID MOVE_SPEED_ADD_MULTIPLY_ID = UUID.fromString("0E769034-8CDD-48A1-88ED-1908F602E127");
    private static final UUID MOVE_SPEED_STACK_MULTIPLY_ID = UUID.fromString("0E769034-8C14-48A1-88ED-1908F602E127");

    public AttributeTypeMovementSpeed() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_MOVESPEED);
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.MOVEMENT_SPEED;
    }

    @Override
    public String getDescription() {
        return "Perk MoveSpeed";
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> MOVE_SPEED_ADD_ID;
            case ADDED_MULTIPLY -> MOVE_SPEED_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> MOVE_SPEED_STACK_MULTIPLY_ID;
        };
    }
}
