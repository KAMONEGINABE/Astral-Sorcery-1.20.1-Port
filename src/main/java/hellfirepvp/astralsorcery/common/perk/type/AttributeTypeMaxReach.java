package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.common.ForgeMod;

public class AttributeTypeMaxReach
extends VanillaAttributeType {
    private static final UUID REACH_ADD_ID = UUID.fromString("E5416922-E446-4E1B-AEE5-04A6B83E17AA");
    private static final UUID REACH_ADD_MULTIPLY_ID = UUID.fromString("E5DD6922-A49F-4E1B-AEE5-04A6B83E17AA");
    private static final UUID REACH_STACK_MULTIPLY_ID = UUID.fromString("E5DD6922-11D4-4E1B-AEE5-04A6B83E17AA");

    public AttributeTypeMaxReach() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_REACH);
    }

    @Override
    public String getDescription() {
        return "Perk MaxReach";
    }

    @Override
    @Nonnull
    public Attribute getAttribute() {
        return ForgeMod.BLOCK_REACH.get();
    }

    @Override
    public UUID getID(ModifierType mode) {
        return switch (mode) {
            case ADDITION -> REACH_ADD_ID;
            case ADDED_MULTIPLY -> REACH_ADD_MULTIPLY_ID;
            case STACKING_MULTIPLY -> REACH_STACK_MULTIPLY_ID;
        };
    }
}
