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
        this.addUsage(this::isAttunedCollector);
        this.addModifier((value, originalValue, propertyLevel, context) ->
                isAttunedCollector(context) ? value * (1.0 + 0.3 * propertyLevel) : value);
    }

    private boolean isAttunedCollector(CalculationContext context) {
        return context.isSource(CrystalPropertiesAS.Sources.SOURCE_COLLECTOR_CRYSTAL)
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
