/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.perk.tree;

import hellfirepvp.astralsorcery.common.perk.AbstractPerk;

import java.awt.geom.Point2D;
import java.util.Objects;

/**
 * Where a perk sits on the tree and how big it is drawn.
 * The drawing itself is done by the client's PerkPointRenderer.
 */
public class PerkTreePoint<T extends AbstractPerk> {

    private static final int SPRITE_SIZE = 11;

    private final Point2D.Float offset;
    private final T perk;
    private int renderSize = SPRITE_SIZE;

    public PerkTreePoint(T perk, Point2D.Float offset) {
        this.offset = offset;
        this.perk = perk;
    }

    public void setRenderSize(int renderSize) {
        this.renderSize = renderSize;
    }

    public int getRenderSize() {
        return renderSize;
    }

    public T getPerk() {
        return perk;
    }

    public Point2D.Float getOffset() {
        return offset;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        return Objects.equals(offset, ((PerkTreePoint<?>) o).offset);
    }

    @Override
    public int hashCode() {
        return Objects.hash(offset);
    }
}
