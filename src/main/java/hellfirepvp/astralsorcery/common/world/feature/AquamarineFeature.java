package hellfirepvp.astralsorcery.common.world.feature;

import com.mojang.serialization.Codec;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import javax.annotation.Nonnull;

/** Aquamarine shale in the sand at the bottom of rivers, lakes and seas. Starts above the solid ground. */
public class AquamarineFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SEARCH_DEPTH = 4;

    public AquamarineFeature(@Nonnull Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        for (int depth = SEARCH_DEPTH; depth >= 0; depth--) {
            BlockPos pos = context.origin().below(depth);
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.WATER) || state.is(BlockTags.ICE)) {
                return level.getBlockState(pos.below()).is(BlockTags.SAND)
                        && level.setBlock(pos.below(), BlocksAS.AQUAMARINE_ORE.get().defaultBlockState(), 2);
            }
        }
        return false;
    }
}
