package hellfirepvp.astralsorcery.common.crystal;

import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crystal.calc.PropertyUsage;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * What the attributes of a crystal do to the things made from it.
 */
public final class CrystalCalculations {

    private CrystalCalculations() {}

    /** Lets every attribute change the value, if it has an effect in the context. */
    public static double calculate(double value, @Nonnull CrystalAttributes attributes,
                                   @Nonnull CalculationContext context) {
        for (CrystalAttributes.Attribute attribute : attributes.getCrystalAttributes()) {
            value = attribute.getProperty().modify(value, attribute.getTier(), context);
        }
        return value;
    }

    /** @param constellation the one the collector crystal collects the starlight of */
    public static double getCollectorCrystalCollectionRate(@Nonnull CrystalAttributes attributes,
                                                           @Nullable IWeakConstellation constellation) {
        return calculate(1.0, attributes, CalculationContext.Builder
                .withSource(CrystalPropertiesAS.Sources.SOURCE_COLLECTOR_CRYSTAL.createInstance(constellation))
                .addUsage(CrystalPropertiesAS.Usages.USE_COLLECTOR_CRYSTAL)
                .build());
    }

    /** Starlight a crystal collects that doesn't work as a collector crystal, like one on a ritual pedestal. */
    public static double getCrystalCollectionRate(@Nonnull CrystalAttributes attributes) {
        return calculate(1.0, attributes, CalculationContext.Builder
                .withUsage(CrystalPropertiesAS.Usages.USE_COLLECTOR_CRYSTAL).build());
    }

    public static double getRitualEffectRangeFactor(@Nonnull CrystalAttributes attributes,
                                                    @Nullable IWeakConstellation constellation) {
        return calculateRitual(attributes, constellation, CrystalPropertiesAS.Usages.USE_RITUAL_RANGE);
    }

    public static double getRitualCostReductionFactor(@Nonnull CrystalAttributes attributes,
                                                      @Nullable IWeakConstellation constellation) {
        return 1.0 / calculateRitual(attributes, constellation, CrystalPropertiesAS.Usages.USE_RITUAL_EFFECT);
    }

    private static double calculateRitual(@Nonnull CrystalAttributes attributes,
                                          @Nullable IWeakConstellation constellation, @Nonnull PropertyUsage usage) {
        return calculate(1.0, attributes, CalculationContext.Builder
                .withSource(CrystalPropertiesAS.Sources.SOURCE_RITUAL_PEDESTAL.createInstance(constellation))
                .addUsage(usage)
                .build());
    }

    public static int getToolDurability(int durability, @Nonnull ItemStack tool) {
        CrystalAttributes attributes = CrystalAttributes.getCrystalAttributes(tool);
        return attributes == null ? durability : (int) Math.round(durability * calculate(1.0, attributes,
                CalculationContext.Builder.withUsage(CrystalPropertiesAS.Usages.USE_TOOL_DURABILITY).build()));
    }

    /** Changes the mining speed or the damage of a tool. */
    public static float getToolEfficiency(float efficiency, @Nonnull ItemStack tool) {
        CrystalAttributes attributes = CrystalAttributes.getCrystalAttributes(tool);
        return attributes == null ? efficiency : (float) (efficiency * calculate(1.0, attributes,
                CalculationContext.Builder.withUsage(CrystalPropertiesAS.Usages.USE_TOOL_EFFECTIVENESS).build()));
    }

    /** Number of lenses one crystal yields, which grows with its size. */
    public static int getSizeCraftingAmount(@Nonnull CrystalAttributes attributes) {
        CrystalAttributes.Attribute size = attributes.getAttribute(CrystalPropertiesAS.Properties.PROPERTY_SIZE);
        return size == null ? 1 : 1 + 2 * size.getTier();
    }
}
