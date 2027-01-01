package hellfirepvp.astralsorcery.common.perk.node;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.perk.modifier.AttributeModifierPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeConstellation;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import net.minecraft.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.Validate;

public class ConstellationPerk
extends AttributeModifierPerk {
    private IConstellation constellation;

    public ConstellationPerk(ResourceLocation name, IConstellation cst, float x, float y) {
        super(name, x, y);
        setConstellation(cst);
    }

    public static ConstellationPerk convertToThis(ResourceLocation perkKey, float x, float y) {
        return new ConstellationPerk(perkKey, null, x, y);
    }

    protected PerkTreePoint<? extends ConstellationPerk> initPerkTreePoint() {
        Validate.notNull(this.constellation);
        return new PerkTreeConstellation<ConstellationPerk>(this, getOffset(), this.constellation, 40);
    }

    public void setConstellation(IConstellation constellation) {
        Validate.isTrue((this.constellation == null ? 1 : 0) != 0);
        Validate.notNull(constellation);
        this.constellation = constellation;
    }

    public IConstellation getConstellation() {
        Validate.notNull(this.constellation);
        return this.constellation;
    }

    @Override
    public void deserializeData(JsonObject perkData) {
        super.deserializeData(perkData);
        this.constellation = null;
        if (perkData.has("constellation")) {
            String cstKey = GsonHelper.getAsString(perkData, "constellation");
            IConstellation cst = ConstellationRegistry.getConstellation(new ResourceLocation(cstKey));
            if (cst == null) {
                throw new JsonParseException("Unknown constellation: " + cstKey);
            }
            setConstellation(cst);
        }
    }

    @Override
    public void serializeData(JsonObject perkData) {
        super.serializeData(perkData);
        if (this.constellation != null) {
            perkData.addProperty("constellation", this.constellation.getRegistryName().toString());
        }
    }
}
