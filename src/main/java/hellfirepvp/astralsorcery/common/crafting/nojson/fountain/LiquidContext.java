package hellfirepvp.astralsorcery.common.crafting.nojson.fountain;

import net.minecraft.core.BlockPos;

import javax.annotation.Nonnull;
import java.util.List;

/** What the neromantic prime remembers while it works. */
public class LiquidContext {

    private final List<BlockPos> digPositions;
    private boolean dugOnce = false;
    private int ticksUntilLiquid = 0;

    public LiquidContext(@Nonnull List<BlockPos> digPositions) {
        this.digPositions = digPositions;
    }

    @Nonnull
    public List<BlockPos> getDigPositions() {
        return digPositions;
    }

    /** @return whether this is the first time */
    public boolean startDigging() {
        boolean first = !dugOnce;
        dugOnce = true;
        return first;
    }

    public boolean tickLiquidProduction(int nextDelay) {
        if (--ticksUntilLiquid > 0) return false;
        ticksUntilLiquid = nextDelay;
        return true;
    }
}
