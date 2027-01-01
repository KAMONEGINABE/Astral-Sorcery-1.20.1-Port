package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.util.RandomOres;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockLayerPositionGenerator;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockPositionGenerator;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomPositionGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import java.util.List;

/** Turns stone around it into ores. Corrupted, it fills the air with stone and ores. */
public class CEffectMineralis extends PositionListEffect<PositionListEffect.Entry> {

    public static final MineralisConfig CONFIG = new MineralisConfig();

    /** Only the corrupted ritual has to leave space for itself, as the other one only changes stone. */
    private final BlockPositionGenerator everywhere = new BlockRandomPositionGenerator();

    public CEffectMineralis() {
        super(ConstellationsAS.MINERALIS, CONFIG.maxAmount.get(), new BlockLayerPositionGenerator());
        excludeRitualColumn();
        selectSphericalPositions();
    }

    @Nonnull
    @Override
    protected Entry createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Nonnull
    @Override
    protected Entry recreateElement(@Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        if (properties.isCorrupted()) {
            peekNewPosition(level, pos, properties)
                    .ifLeft(entry -> fill(level, entry.getPos()))
                    .ifRight(at -> sendConstellationPing(level, at));
        } else {
            peekNewPosition(level, pos, properties, everywhere)
                    .ifLeft(entry -> {
                        if (!CONFIG.isReplaceable(level.getBlockState(entry.getPos()))
                                || !placeOre(level, entry.getPos())) {
                            sendConstellationPing(level, entry.getPos());
                        }
                    })
                    .ifRight(at -> sendConstellationPing(level, at));
        }
    }

    private static void fill(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean ore = RAND.nextInt(25) == 0;
        if ((state.isAir() || ore && state.is(Blocks.STONE)) && !(ore && placeOre(level, pos))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
    }

    private static boolean placeOre(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        return RandomOres.MINERALIS_RITUAL.getRandomBlock(level.getRandom())
                .map(ore -> level.setBlockAndUpdate(pos, ore.defaultBlockState())).orElse(false);
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class MineralisConfig extends CountConfig {

        private ForgeConfigSpec.ConfigValue<List<? extends String>> replaceableBlocks;

        MineralisConfig() {
            super("mineralis", 5, 2, 1);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            replaceableBlocks = builder.comment("Blocks that the ritual may replace by ore")
                    .defineListAllowEmpty(List.of("replaceableBlocks"), () -> List.of("minecraft:stone"),
                            entry -> entry instanceof String id && ResourceLocation.isValidResourceLocation(id));
        }

        boolean isReplaceable(@Nonnull BlockState state) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            return id != null && replaceableBlocks.get().contains(id.toString());
        }
    }
}
