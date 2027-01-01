/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.perk.tree;

import hellfirepvp.astralsorcery.common.perk.node.MajorPerk;

import java.awt.geom.Point2D;

/** A major perk: bigger, with a halo behind it. */
public class PerkTreeMajor<T extends MajorPerk> extends PerkTreePoint<T> {

    public PerkTreeMajor(T perk, Point2D.Float offset) {
        super(perk, offset);
        setRenderSize((int) (getRenderSize() * 1.4));
    }
}
