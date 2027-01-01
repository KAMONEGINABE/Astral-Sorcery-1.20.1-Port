package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AttributeTypeMeleeAttackDamage
extends VanillaAttributeType {
    private static final UUID MELEE_ATTACK_DAMAGE_BOOST_ADD_ID = UUID.fromString("020E0DFB-87AE-4653-9556-831010FF91A0");
    private static final UUID MELEE_ATTACK_DAMAGE_BOOST_ADD_MULTIPLY_ID = UUID.fromString("020E0DFB-87AE-4653-95D6-831010FF91A1");
    private static final UUID MELEE_ATTACK_DAMAGE_BOOST_STACK_MULTIPLY_ID = UUID.fromString("020E0DFB-87AE-4653-9F56-831010FF91A2");

    public AttributeTypeMeleeAttackDamage() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_MELEE_DAMAGE);
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return Attributes.ATTACK_DAMAGE;
    }

    @Override
    public String getDescription() {
        return "Perk AttackDamage";
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> MELEE_ATTACK_DAMAGE_BOOST_ADD_ID;
            case ADDED_MULTIPLY -> MELEE_ATTACK_DAMAGE_BOOST_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> MELEE_ATTACK_DAMAGE_BOOST_STACK_MULTIPLY_ID;
        };
    }
}
