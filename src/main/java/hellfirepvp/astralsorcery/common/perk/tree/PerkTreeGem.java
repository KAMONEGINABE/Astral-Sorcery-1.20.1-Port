/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.perk.tree;

import hellfirepvp.astralsorcery.common.perk.AbstractPerk;

import java.awt.geom.Point2D;

/** A gem socket: bigger, with a halo behind it and the socketed gem on top. */
public class PerkTreeGem<T extends AbstractPerk> extends PerkTreePoint<T> {

    public PerkTreeGem(T perk, Point2D.Float offset) {
        super(perk, offset);
        setRenderSize((int) (getRenderSize() * 1.4));
    }
}
