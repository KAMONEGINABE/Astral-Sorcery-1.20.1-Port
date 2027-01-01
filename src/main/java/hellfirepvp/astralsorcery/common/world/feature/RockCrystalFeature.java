package hellfirepvp.astralsorcery.common.world.feature;

import com.mojang.serialization.Codec;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.DataAS;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import javax.annotation.Nonnull;

/** A single rock crystal ore, that the resonating wand can find. */
public class RockCrystalFeature extends Feature<NoneFeatureConfiguration> {

    public RockCrystalFeature(@Nonnull Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin().immutable();
        if (!level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)
                || !level.setBlock(pos, BlocksAS.ROCK_CRYSTAL_ORE.get().defaultBlockState(), 2)) {
            return false;
        }
        // Worlds generate in other threads, the saved data isn't made for that
        ServerLevel serverLevel = level.getLevel();
        serverLevel.getServer().execute(() ->
                DataAS.DOMAIN_AS.getData(serverLevel, DataAS.KEY_ROCK_CRYSTAL_BUFFER).addOre(pos));
        return true;
    }
}
