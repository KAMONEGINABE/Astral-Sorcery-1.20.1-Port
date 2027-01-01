package hellfirepvp.astralsorcery.common.perk.node;

import hellfirepvp.astralsorcery.common.perk.modifier.AttributeModifierPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeMajor;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import net.minecraft.resources.ResourceLocation;

public class MajorPerk
extends AttributeModifierPerk {
    public MajorPerk(ResourceLocation name, float x, float y) {
        super(name, x, y);
        setCategory(CATEGORY_MAJOR);
    }

    protected PerkTreePoint<? extends MajorPerk> initPerkTreePoint() {
        return new PerkTreeMajor<MajorPerk>(this, getOffset());
    }
}
