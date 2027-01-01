package hellfirepvp.astralsorcery.common.perk.reader;

import com.google.common.collect.Maps;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

@OnlyIn(Dist.CLIENT)
public class PerkAttributeInterpreter {
    private final Map<PerkAttributeType, PerkAttributeReader> attributeReaderOverrides = Maps.newHashMap();
    private PerkAttributeMap attributeMap;
    private final Player player;

    private PerkAttributeInterpreter(PerkAttributeMap attributeMap, Player player) {
        this.attributeMap = attributeMap;
        this.player = player;
    }

    public static PerkAttributeInterpreter defaultInterpreter(Player player) {
        return new Builder(player).build();
    }

    @Nullable
    public PerkStatistic getValue(PerkAttributeType type) {
        if (this.attributeReaderOverrides.containsKey(type)) {
            return this.attributeReaderOverrides.get(type).getStatistics(this.attributeMap, this.player);
        }
        PerkAttributeReader reader = type.getReader();
        if (reader != null) {
            return reader.getStatistics(this.attributeMap, this.player);
        }
        return null;
    }

    public static class Builder {
        private final PerkAttributeInterpreter reader;

        private Builder(Player player) {
            this.reader = new PerkAttributeInterpreter(null, player);
        }

        public static Builder newBuilder(Player player) {
            return new Builder(player);
        }

        public Builder overrideAttributeMap(PerkAttributeMap map) {
            this.reader.attributeMap = map;
            return this;
        }

        public Builder overrideReader(PerkAttributeType type, PerkAttributeReader reader) {
            this.reader.attributeReaderOverrides.put(type, reader);
            return this;
        }

        public PerkAttributeInterpreter build() {
            if (this.reader.attributeMap == null) {
                this.reader.attributeMap = PerkAttributeHelper.getOrCreateMap(this.reader.player, LogicalSide.CLIENT);
            }
            return this.reader;
        }
    }
}
