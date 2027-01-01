package hellfirepvp.astralsorcery.common.perk.node;

import net.minecraft.resources.ResourceLocation;

public class KeyPerk
extends MajorPerk {
    public KeyPerk(ResourceLocation name, float x, float y) {
        super(name, x, y);
        setCategory(CATEGORY_KEY);
    }
}
