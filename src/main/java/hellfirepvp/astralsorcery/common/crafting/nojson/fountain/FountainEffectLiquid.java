package hellfirepvp.astralsorcery.common.crafting.nojson.fountain;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.lib.CapabilitiesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityFountain;
import hellfirepvp.astralsorcery.common.util.BlockDropCaptureAssist;
import hellfirepvp.astralsorcery.common.util.block.BlockGeometry;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import java.util.List;

/** Digs a hole down to the bottom of the world and brings up the liquid that is hidden below the chunk. */
public class FountainEffectLiquid extends FountainEffect<LiquidContext> {

    private static final int DIG_INTERVAL = 32;
    private static final int DIG_RADIUS = 5;

    public FountainEffectLiquid() {
        super(AstralSorcery.key("effect_liquid"));
    }

    @Nonnull
    @Override
    public LiquidContext createContext(@Nonnull BlockEntityFountain fountain) {
        int bottom = fountain.getLevel() == null ? 0 : fountain.getLevel().getMinBuildHeight();
        return new LiquidContext(
                BlockGeometry.getVerticalCone(fountain.getBlockPos().below(3), DIG_RADIUS, bottom));
    }

    @Override
    public void tickRunning(@Nonnull ServerLevel level, @Nonnull BlockEntityFountain fountain,
                            @Nonnull LiquidContext context) {
        if (context.startDigging() || fountain.getTicksExisted() % DIG_INTERVAL == 0) {
            dig(level, context.getDigPositions());
        }
        if (context.tickLiquidProduction(20 + level.getRandom().nextInt(10))) {
            produceLiquid(level, fountain);
        }
    }

    private static void produceLiquid(@Nonnull ServerLevel level, @Nonnull BlockEntityFountain fountain) {
        LevelChunk chunk = level.getChunkAt(fountain.getBlockPos());
        chunk.getCapability(CapabilitiesAS.CHUNK_FLUID()).ifPresent(entry -> {
            int amount = 200 + level.getRandom().nextInt(400);
            int fillable = fountain.getTank().fill(entry.drain(amount, IFluidHandler.FluidAction.SIMULATE),
                    IFluidHandler.FluidAction.SIMULATE);
            if (fillable > 0) {
                fountain.getTank().fill(entry.drain(fillable, IFluidHandler.FluidAction.EXECUTE),
                        IFluidHandler.FluidAction.EXECUTE);
                chunk.setUnsaved(true);
            }
        });
    }

    /** Whatever is dug out is gone. */
    private static void dig(@Nonnull ServerLevel level, @Nonnull List<BlockPos> positions) {
        BlockDropCaptureAssist.startCapturing();
        try {
            for (BlockPos pos : positions) {
                if (!level.isLoaded(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0
                        && !(state.getBlock() instanceof LiquidBlock)) {
                    BlockUtils.breakBlockWithoutPlayer(level, pos, state, ItemStack.EMPTY, true, true);
                }
            }
        } finally {
            BlockDropCaptureAssist.getCapturedStacksAndStop();
        }
    }
}
