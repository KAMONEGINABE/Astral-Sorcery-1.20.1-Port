package hellfirepvp.astralsorcery.common.block.marble;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** Pillar of sooty marble. */
public class BlockBlackMarblePillar extends BlockPillar {

    public BlockBlackMarblePillar() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(2.0F, 8.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops());
    }
}
