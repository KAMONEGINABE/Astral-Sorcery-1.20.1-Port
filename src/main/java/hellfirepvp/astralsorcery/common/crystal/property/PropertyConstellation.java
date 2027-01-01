/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.crystal.property;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crystal.CalculationContext;
import hellfirepvp.astralsorcery.common.crystal.CrystalProperty;
import hellfirepvp.astralsorcery.common.crystal.calc.AttunedSourceInstance;
import hellfirepvp.astralsorcery.common.crystal.calc.PropertySource;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchProgression;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;

/**
 * Crystal property for a specific constellation attunement on a crystal.
 *
 * <p>1.16 → 1.20: ForgeRegistryEntry removed; carry ResourceLocation directly.</p>
 */
public class PropertyConstellation extends CrystalProperty {

    private final IWeakConstellation cst;

    public PropertyConstellation(IWeakConstellation cst) {
        super(AstralSorcery.key("constellation." + cst.getSimpleName()));
        this.cst = cst;
        this.setRequiredResearch(ResearchProgression.ATTUNEMENT);
        addBonus(CrystalPropertiesAS.Sources.SOURCE_COLLECTOR_CRYSTAL, 0.3);
        addBonus(CrystalPropertiesAS.Sources.SOURCE_RITUAL_PEDESTAL, 0.35);
    }

    /** Makes crystals that are attuned to this constellation work better where the source uses them. */
    private void addBonus(PropertySource<?, ?> source, double bonusPerLevel) {
        this.addUsage(context -> isAttuned(context, source));
        this.addModifier((value, originalValue, propertyLevel, context) ->
                isAttuned(context, source) ? value * (1.0 + bonusPerLevel * propertyLevel) : value);
    }

    private boolean isAttuned(CalculationContext context, PropertySource<?, ?> source) {
        return context.isSource(source)
                && cst.equals(context.<AttunedSourceInstance>getSource().getAttunedConstellation());
    }

    public IWeakConstellation getConstellation() {
        return cst;
    }

    @Override
    public int getMaxTier() {
        return 2;
    }

    @Override
    public boolean canSee(PlayerProgress progress) {
        return super.canSee(progress) && progress.hasDiscovered(cst.getRegistryName());
    }
}
