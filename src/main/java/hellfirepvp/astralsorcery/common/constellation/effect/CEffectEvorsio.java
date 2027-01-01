package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.BlockDropCaptureAssist;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockSpherePositionGenerator;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Breaks the blocks around it, and has their drops appear at the ritual. Spares blocks like those that stand
 * around the pedestal. Corrupted, it fills up the ground below it.
 */
public class CEffectEvorsio extends PositionListEffect<PositionListEffect.Entry> {

    private static final float MAX_HARDNESS = 75F;

    public static final Config CONFIG = new Config("evorsio", 6, 1);

    public CEffectEvorsio() {
        super(ConstellationsAS.EVORSIO, 1, new BlockSpherePositionGenerator());
        excludeRitualPositions();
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
        peekNewPosition(level, pos, properties)
                .ifRight(at -> sendConstellationPing(level, at))
                .ifLeft(entry -> {
                    if (properties.isCorrupted()) {
                        fill(level, pos, entry.getPos(), properties.getSize());
                    } else {
                        breakBlock(level, pos, entry.getPos());
                    }
                });
    }

    private void breakBlock(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockPos at) {
        BlockEntityRitualPedestal pedestal = getPedestal(level, pos);
        if (pedestal == null) return;
        BlockState state = level.getBlockState(at);
        if (!canBreak(level, at, state) || pedestal.getConfiguredBlockStates().contains(state)) {
            sendConstellationPing(level, at);
            return;
        }
        List<ItemStack> drops;
        BlockDropCaptureAssist.startCapturing();
        try {
            BlockUtils.breakBlockWithoutPlayer(level, at, state, ItemStack.EMPTY, true, true);
        } finally {
            drops = BlockDropCaptureAssist.getCapturedStacksAndStop();
        }
        drops.forEach(drop -> ItemUtils.dropItemNaturally(level,
                pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, drop));
    }

    private static boolean canBreak(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockState state) {
        if (state.isAir() || state.is(BlocksAS.CELESTIAL_COLLECTOR_CRYSTAL.get())
                || state.is(BlocksAS.COLLECTOR_CRYSTAL.get()) || state.is(BlocksAS.LENS.get())
                || state.is(BlocksAS.PRISM.get())) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness < MAX_HARDNESS;
    }

    private static void fill(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockPos at, double size) {
        if (at.getY() >= pos.getY() || !level.isEmptyBlock(at)) return;
        double distance = pos.distSqr(at) / (size * size);
        Block block = Blocks.COBBLESTONE;
        if (distance <= 0.25) {
            block = Blocks.STONE;
        } else if (distance >= 0.85 && RAND.nextInt(4) == 0) {
            block = Blocks.DIRT;
        }
        level.setBlockAndUpdate(at, block.defaultBlockState());
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }
}
