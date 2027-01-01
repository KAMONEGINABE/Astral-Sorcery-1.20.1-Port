package hellfirepvp.astralsorcery.common.perk.reader;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeLimiter;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import org.apache.commons.lang3.tuple.Pair;

public class ReaderPercentageAttribute
extends PerkAttributeReader {
    private double defaultValue;

    public ReaderPercentageAttribute(PerkAttributeType type) {
        super(type);
        this.defaultValue = type.isMultiplicative() ? 1.0 : 0.0;
    }

    public <T extends ReaderPercentageAttribute> T setDefaultValue(float defaultValue) {
        if (!getType().isMultiplicative()) {
            this.defaultValue = defaultValue;
        }
        return (T)(this);
    }

    @Override
    public double getDefaultValue(PerkAttributeMap statMap, Player player, LogicalSide side) {
        return this.defaultValue;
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
            limitStr = I18n.get("perk.reader.astralsorcery.limit.percent", (Object[])new Object[]{Mth.floor((double)(limit * 100.0))});
        }
        double value = statMap.modifyValue(player, ResearchHelper.getProgress(player, LogicalSide.CLIENT), getType(), (float)getDefaultValue(statMap, player, LogicalSide.CLIENT));
        String postProcess = "";
        double postValue = AttributeEvent.postProcessModded(player, getType(), value);
        if (Math.abs(value - postValue) > 1.0E-4 && (limit == null || Math.abs(postValue - limit) > 1.0E-4)) {
            if (Math.abs(postValue) >= 1.0E-4) {
                postProcess = I18n.get("perk.reader.astralsorcery.postprocess.default", (Object[])new Object[]{formatForDisplay(postValue)});
            }
            value = postValue;
        }
        if (getType().isMultiplicative()) {
            value -= 1.0;
        }
        return new PerkStatistic(getType(), formatForDisplay(value), limitStr, postProcess);
    }

    protected String formatForDisplay(double value) {
        return ((value *= 100.0) >= 0.0 ? "+" : "") + ReaderPercentageAttribute.formatDecimal(value) + "%";
    }
}
