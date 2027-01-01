package hellfirepvp.astralsorcery.common.tile.base;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/** A block entity that has an effect on an area, which the resonator can show. */
public interface TileAreaOfInfluence {

    /** @return null for white */
    @Nullable
    Color getEffectColor();

    @Nonnull
    Vec3 getEffectPosition();

    float getRadius();

    boolean providesEffect();
}
