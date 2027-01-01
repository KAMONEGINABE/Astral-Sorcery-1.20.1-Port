package hellfirepvp.astralsorcery.common.perk.reader;

import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeLimiter;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeBreakSpeed;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import org.apache.commons.lang3.tuple.Pair;

public class ReaderBreakSpeed
extends ReaderFlatAttribute {
    public ReaderBreakSpeed(PerkAttributeType type) {
        super(type, 1.0);
    }

        @Override
    public double getDefaultValue(PerkAttributeMap statMap, Player player, LogicalSide side) {
        double speed;
        AttributeTypeBreakSpeed.evaluateBreakSpeedWithoutPerks = true;
        try {
            speed = player.getDigSpeed(Blocks.COBBLESTONE.defaultBlockState(), BlockPos.ZERO);
        }
        finally {
            AttributeTypeBreakSpeed.evaluateBreakSpeedWithoutPerks = false;
        }
        return speed;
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
        double value = player.getDigSpeed(Blocks.COBBLESTONE.defaultBlockState(), BlockPos.ZERO);
        String postProcess = "";
        double post = AttributeEvent.postProcessModded(player, getType(), value);
        if (Math.abs(value - post) > 1.0E-4 && (limit == null || Math.abs(post - limit) > 1.0E-4)) {
            if (Math.abs(post) >= 1.0E-4) {
                postProcess = I18n.get("perk.reader.astralsorcery.postprocess.default", (Object[])new Object[]{(post >= 0.0 ? "+" : "") + ReaderBreakSpeed.formatDecimal(post)});
            }
            value = post;
        }
        String strOut = (value >= 0.0 ? "+" : "") + ReaderBreakSpeed.formatDecimal(value);
        return new PerkStatistic(getType(), strOut, limitStr, postProcess);
    }
}
