/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.perk.tree;

import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;

import java.awt.geom.Point2D;

/** A root or constellation perk: the constellation is drawn over it once it is discovered. */
public class PerkTreeConstellation<T extends AbstractPerk> extends PerkTreePoint<T> {

    public static final int ROOT_SPRITE_SIZE = 50;
    public static final int MINOR_SPRITE_SIZE = 40;

    private final IConstellation associatedConstellation;
    private final int perkSpriteSize;

    public PerkTreeConstellation(T perk, Point2D.Float offset, IConstellation associatedConstellation, int perkSpriteSize) {
        super(perk, offset);
        this.associatedConstellation = associatedConstellation;
        this.perkSpriteSize = perkSpriteSize;
        setRenderSize(perkSpriteSize / 2);
    }

    public IConstellation getAssociatedConstellation() {
        return associatedConstellation;
    }

    public int getPerkSpriteSize() {
        return perkSpriteSize;
    }

    /** Perks are told apart by where they are. */
    @Override
    public boolean equals(Object o) {
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
