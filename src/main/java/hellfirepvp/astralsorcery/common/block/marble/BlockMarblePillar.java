package hellfirepvp.astralsorcery.common.block.marble;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** Pillar of marble. */
public class BlockMarblePillar extends BlockPillar {

    public BlockMarblePillar() {
        super(Properties.of()
                .mapColor(MapColor.QUARTZ)
                .strength(3.0F, 5.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops(), 2, 0, 4);
    }
}
