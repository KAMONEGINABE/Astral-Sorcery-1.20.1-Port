package hellfirepvp.astralsorcery.common.block.tile.fountain;

import hellfirepvp.astralsorcery.common.crafting.nojson.FountainEffectRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect;

import javax.annotation.Nonnull;

/** Was never finished, and does the same as the neromantic prime. */
public class BlockFountainPrimeOre extends BlockFountainPrime {

    @Nonnull
    @Override
    public FountainEffect<?> getEffect() {
        return FountainEffectRegistry.EFFECT_LIQUID;
    }
}
