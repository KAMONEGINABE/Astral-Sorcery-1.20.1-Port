package hellfirepvp.astralsorcery.common.perk.reader;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeLimiter;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.registries.RegistryObject;
import org.apache.commons.lang3.tuple.Pair;

public class ReaderVanillaAttribute
extends PerkAttributeReader {
    protected final RegistryObject<Attribute> attribute;
    protected boolean formatAsDecimal = false;

    public ReaderVanillaAttribute(PerkAttributeType type, RegistryObject<Attribute> reference) {
        super(type);
        this.attribute = reference;
    }

    public <T extends ReaderVanillaAttribute> T formatAsDecimal() {
        this.formatAsDecimal = true;
        return (T)(this);
    }

    @Override
    public double getDefaultValue(PerkAttributeMap statMap, Player player, LogicalSide side) {
        return player.getAttribute(this.attribute.get()).getBaseValue();
    }

    @Override
    public double getModifierValueForMode(PerkAttributeMap statMap, Player player, LogicalSide side, ModifierType mode) {
        return statMap.getModifier(player, ResearchHelper.getProgress(player, side), getType(), mode);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public PerkStatistic getStatistics(PerkAttributeMap statMap, Player player) {
        String limitStr = "";
        Double limit = null;
        if (PerkAttributeLimiter.hasLimit(getType())) {
            Pair<Double, Double> limits = PerkAttributeLimiter.getLimit(getType());
            limit = (Double)limits.getRight();
            limitStr = I18n.get("perk.reader.astralsorcery.limit.default", (Object[])new Object[]{Mth.floor((double)limit)});
        }
        double value = getDefaultValue(statMap, player, LogicalSide.CLIENT);
        value = statMap.modifyValue(player, ResearchHelper.getProgress(player, LogicalSide.CLIENT), getType(), (float)value);
        String postProcess = "";
        double post = AttributeEvent.postProcessVanilla(value, player.getAttribute(this.attribute.get()));
        if (Math.abs(value - post) > 1.0E-4 && (limit == null || Math.abs(post - limit) > 1.0E-4)) {
            if (Math.abs(post) >= 1.0E-4) {
                postProcess = I18n.get("perk.reader.astralsorcery.postprocess.default", (Object[])new Object[]{formatForDisplay(post)});
            }
            value = post;
        }
        return new PerkStatistic(getType(), formatForDisplay(value), limitStr, postProcess);
    }

    protected String formatForDisplay(double value) {
        String valueStr = this.formatAsDecimal ? ReaderVanillaAttribute.formatDecimal(value) : String.valueOf(Mth.floor((double)value));
        return valueStr;
    }
}
