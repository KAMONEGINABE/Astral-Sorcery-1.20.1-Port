package hellfirepvp.astralsorcery.common.tile.base;

import hellfirepvp.astralsorcery.common.lib.GameRulesAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Base class for tickable block entities.
 * In 1.16 this implemented ITickableTileEntity; in 1.20 the block class
 * must provide a {@code BlockEntityTicker} via its {@code getTicker()} method.
 *
 * <p>1.16 -> 1.20 changes:
 * ITickableTileEntity.tick() -> static ticker method via Block#getTicker.
 * The actual tick logic lives in {@link #tick()} which is called by the
 * static ticker function created by the block class.</p>
 *
 * <p>Usage in Block class:
 * <pre>{@code
 * @Override
 * public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
 *     return createTickerHelper(type, MY_TYPE.get(), BlockEntityTick::tickStatic);
 * }
 * }</pre>
 * </p>
 */
public abstract class BlockEntityTick extends BlockEntitySynchronized {

    private static final int SKY_CHECK_INTERVAL = 20;
    private static final int STRUCTURE_CHECK_INTERVAL = 10;

    private boolean firstTick = true;
    private int tickCount = 0;

    private boolean seesSky = false;
    private int lastSkyCheck = -1;
    private boolean multiblock = false;
    private int lastStructureCheck = -1;
    @Nullable
    private PatternBlockArray checkedStructure = null;

    protected BlockEntityTick(@Nonnull BlockEntityType<?> type, @Nonnull BlockPos pos,
                              @Nonnull BlockState state) {
        super(type, pos, state);
    }

    /**
     * Static ticker function to be used with Block#getTicker via
     * {@code createTickerHelper(type, expected, BlockEntityTick::tickStatic)}.
     */
    public static void tickStatic(@Nonnull Level level, @Nonnull BlockPos pos,
                                  @Nonnull BlockState state, @Nonnull BlockEntityTick be) {
        be.tick();
    }

    /**
     * Called every game tick. Override in subclasses for per-tick logic.
     * Replaces 1.16's ITickableTileEntity#tick().
     */
    public void tick() {
        if (firstTick) {
            firstTick = false;
            onFirstTick();
        }
        tickCount++;
    }

    public int getTicksExisted() {
        return tickCount;
    }

    /** The multiblock structure this needs around it at the moment, null if it needs none. */
    @Nullable
    public PatternBlockArray getRequiredStructure() {
        return null;
    }

    /** Whether the sky also counts as visible in dimensions that don't have one. */
    protected boolean seesSkyInNoSkyWorlds() {
        return false;
    }

    /**
     * Whether the sky is visible above this. The server looks from time to time when asked,
     * clients know what it last found.
     */
    public boolean doesSeeSky() {
        Level level = getLevel();
        if (level == null || level.isClientSide()) return seesSky;
        if (lastSkyCheck == -1 || tickCount - lastSkyCheck >= SKY_CHECK_INTERVAL) {
            lastSkyCheck = tickCount;
            boolean found = level.getGameRules().getBoolean(GameRulesAS.IGNORE_SKYLIGHT_CHECK_RULE)
                    || seesSkyInNoSkyWorlds() && !level.dimensionType().hasSkyLight()
                    || level.canSeeSky(getBlockPos().above());
            if (found != seesSky) {
                seesSky = found;
                markForUpdate();
            }
        }
        return seesSky;
    }

    /**
     * Whether the structure this needs is complete. The server looks from time to time when asked,
     * clients know what it last found.
     *
     * @return false if this needs no structure
     */
    public boolean hasMultiblock() {
        Level level = getLevel();
        if (level == null || level.isClientSide()) return multiblock;
        PatternBlockArray structure = getRequiredStructure();
        if (structure != checkedStructure || lastStructureCheck == -1
                || tickCount - lastStructureCheck >= STRUCTURE_CHECK_INTERVAL) {
            checkMultiblock(level, structure);
        }
        return multiblock;
    }

    /** Like {@link #hasMultiblock()}, but never relies on an earlier look. */
    public boolean checkMultiblock() {
        Level level = getLevel();
        if (level != null && !level.isClientSide()) {
            checkMultiblock(level, getRequiredStructure());
        }
        return multiblock;
    }

    private void checkMultiblock(@Nonnull Level level, @Nullable PatternBlockArray structure) {
        if (structure != null && !structure.isAreaLoaded(level, getBlockPos())) {
            return;
        }
        checkedStructure = structure;
        lastStructureCheck = tickCount;
        boolean found = structure != null && structure.matches(level, getBlockPos());
        if (found != multiblock) {
            multiblock = found;
            onMultiblockChanged(found);
            markForUpdate();
        }
    }

    /** Called on the server when the structure got completed or broken. */
    protected void onMultiblockChanged(boolean hasMultiblock) {}

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        this.seesSky = compound.getBoolean("doesSeeSky");
        this.multiblock = compound.getBoolean("hasMultiblock");
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.putBoolean("doesSeeSky", this.seesSky);
        compound.putBoolean("hasMultiblock", this.multiblock);
    }

    /**
     * Called once on the first tick after the block entity is loaded.
     * Useful for deferred initialization that requires a fully loaded level.
     */
    protected void onFirstTick() {}

    /**
     * Convenience: check if currently on client side.
     */
    protected boolean isClientSide() {
        net.minecraft.world.level.Level level = getLevel();
        return level != null && level.isClientSide();
    }
}
