package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.common.block.tile.BlockPrism;
import hellfirepvp.astralsorcery.common.item.lens.ItemColoredLens.LensColor;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** A lens that splits the starlight it gets evenly between any number of links. */
public class BlockEntityPrism extends BlockEntityLens {

    public BlockEntityPrism(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.PRISM.get(), pos, state);
    }

    @Override
    protected boolean isSingleLink() {
        return false;
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        // Prisms saved by older versions don't have the block state for their lens yet
        updateLensState();
    }

    @Nullable
    @Override
    public LensColor setLensColor(@Nullable LensColor color) {
        LensColor previous = super.setLensColor(color);
        updateLensState();
        return previous;
    }

    /** Shows or hides the glass of the colored lens on the block model. */
    private void updateLensState() {
        Level level = getLevel();
        BlockState state = getBlockState();
        boolean colored = getLensColor() != null;
        if (level != null && !level.isClientSide() && state.hasProperty(BlockPrism.HAS_COLORED_LENS)
                && state.getValue(BlockPrism.HAS_COLORED_LENS) != colored) {
            level.setBlock(getBlockPos(), state.setValue(BlockPrism.HAS_COLORED_LENS, colored), Block.UPDATE_ALL);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected void onDataReceived() {
        super.onDataReceived();
        Level level = getLevel();
        if (level != null) {
            // Rebuild the chunk mesh, the color of the lens may have changed
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }
}
