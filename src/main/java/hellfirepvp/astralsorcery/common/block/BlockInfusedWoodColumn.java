package hellfirepvp.astralsorcery.common.block;

import hellfirepvp.astralsorcery.common.block.marble.BlockPillar;

/** Column of infused wood: thinner than the marble pillars, with plates at its ends. */
public class BlockInfusedWoodColumn extends BlockPillar {

    public BlockInfusedWoodColumn() {
        super(BlockInfusedWood.defaultProperties(), 4, 2, 2);
    }
}
