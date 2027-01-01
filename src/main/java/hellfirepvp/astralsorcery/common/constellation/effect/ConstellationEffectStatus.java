package hellfirepvp.astralsorcery.common.constellation.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nonnull;

/** A ritual that doesn't get stronger with more starlight, and runs once per tick while there is any. */
public interface ConstellationEffectStatus {

    void runStatusEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                         @Nonnull ConstellationEffectProperties properties);
}
