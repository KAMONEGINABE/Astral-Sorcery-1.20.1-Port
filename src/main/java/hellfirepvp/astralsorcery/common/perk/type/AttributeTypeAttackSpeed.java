package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeAttackSpeed
extends VanillaAttributeType {
    private static final UUID ATTACK_SPEED_ADD_ID = UUID.fromString("79D9A08D-3A36-45CA-BAB9-899ADE702530");
    private static final UUID ATTACK_SPEED_ADD_MULTIPLY_ID = UUID.fromString("79D9AFAA-3A36-45CA-BAB9-899ADE702530");
    private static final UUID ATTACK_SPEED_STACK_MULTIPLY_ID = UUID.fromString("8ED9ABB5-3A36-45CA-BAB9-899ADE702530");

    public AttributeTypeAttackSpeed() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_ATTACK_SPEED);
    }

    @Override
    public String getDescription() {
        return "Perk AttackSpeed";
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.ATTACK_SPEED;
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> ATTACK_SPEED_ADD_ID;
            case ADDED_MULTIPLY -> ATTACK_SPEED_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> ATTACK_SPEED_STACK_MULTIPLY_ID;
        };
    }
}
