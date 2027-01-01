/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.world.feature;

import com.mojang.serialization.Codec;
import hellfirepvp.astralsorcery.common.world.WorldGenerationAS;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import javax.annotation.Nonnull;
import java.util.stream.Stream;

/**
 * Moves a position to a random height between 0 and {@code spread} blocks above where it was. This is what
 * flowers went through before 1.18: after the heightmap it leaves some at the surface, and most in the caves
 * below.
 */
public class SpreadAbovePlacement extends PlacementModifier {

    public static final Codec<SpreadAbovePlacement> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("spread")
            .xmap(SpreadAbovePlacement::new, placement -> placement.spread).codec();

    private final int spread;

    public SpreadAbovePlacement(int spread) {
        this.spread = spread;
    }

    @Override
    @Nonnull
    public Stream<BlockPos> getPositions(@Nonnull PlacementContext context, @Nonnull RandomSource random,
                                         @Nonnull BlockPos pos) {
        int range = pos.getY() + spread;
        return range <= 0 ? Stream.empty() : Stream.of(pos.atY(random.nextInt(range)));
    }

    @Override
    @Nonnull
    public PlacementModifierType<?> type() {
        return WorldGenerationAS.SPREAD_ABOVE.get();
    }
}
