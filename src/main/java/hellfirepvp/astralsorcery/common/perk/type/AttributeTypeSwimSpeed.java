package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.common.ForgeMod;

public class AttributeTypeSwimSpeed
extends VanillaAttributeType {
    private static final UUID SWIM_SPEED_ADD_ID = UUID.fromString("0E769034-8C58-48A1-88ED-220FA604E147");
    private static final UUID SWIM_SPEED_ADD_MULTIPLY_ID = UUID.fromString("0E769034-8CDD-48A1-88ED-220FA604E147");
    private static final UUID SWIM_SPEED_STACK_MULTIPLY_ID = UUID.fromString("0E769034-8C14-48A1-88ED-220FA604E147");

    public AttributeTypeSwimSpeed() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_SWIMSPEED);
    }

    @Override
    public String getDescription() {
        return "Perk SwimSpeed";
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return ForgeMod.SWIM_SPEED.get();
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> SWIM_SPEED_ADD_ID;
            case ADDED_MULTIPLY -> SWIM_SPEED_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> SWIM_SPEED_STACK_MULTIPLY_ID;
        };
    }
}
