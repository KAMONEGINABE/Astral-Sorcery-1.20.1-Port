package hellfirepvp.astralsorcery.common.perk.reader;

import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import hellfirepvp.astralsorcery.common.registry.internal.NamedEntry;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import java.text.DecimalFormat;

public abstract class PerkAttributeReader
extends NamedEntry {
    private static final DecimalFormat percentageFormat = new DecimalFormat("0.00");
    private final PerkAttributeType type;

    protected PerkAttributeReader(PerkAttributeType type) {
        this.type = type;
        setRegistryName(this.type.getRegistryName());
    }

    public final PerkAttributeType getType() {
        return this.type;
    }

    @OnlyIn(Dist.CLIENT)
    public abstract PerkStatistic getStatistics(PerkAttributeMap var1, Player var2);

    public abstract double getDefaultValue(PerkAttributeMap var1, Player var2, LogicalSide var3);

    public abstract double getModifierValueForMode(PerkAttributeMap var1, Player var2, LogicalSide var3, ModifierType var4);

    public static String formatDecimal(double decimal) {
        return percentageFormat.format(decimal);
    }
}
