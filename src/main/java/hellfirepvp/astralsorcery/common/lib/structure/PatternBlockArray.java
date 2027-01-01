package hellfirepvp.astralsorcery.common.lib.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Replacement for ObserverLib's PatternBlockArray.
 * Defines a multiblock structure pattern with relative block positions
 * and their expected states. Supports both exact BlockState matching
 * and polymorphic MatchableState matching.
 *
 * Used by StructuresAS to define altar, pedestal, infuser, etc. patterns.
 */
public class PatternBlockArray {

    private final ResourceLocation registryName;
    private final Map<BlockPos, MatchableState> pattern = new LinkedHashMap<>();
    private BoundingBox bounds = null;

    public PatternBlockArray(@Nonnull ResourceLocation registryName) {
        this.registryName = registryName;
    }

    @Nonnull
    public ResourceLocation getRegistryName() {
        return this.registryName;
    }

    /**
     * Add a block to the pattern that has to be in exactly this state.
     */
    public void addBlock(@Nonnull BlockState state, int x, int y, int z) {
        addBlock(new MatchableState() {
            @Nonnull
            @Override
            public BlockState getDescriptiveState(long tick) {
                return state;
            }

            @Override
            public boolean matches(@Nonnull BlockState worldState) {
                return worldState == state;
            }
        }, x, y, z);
    }

    /**
     * Add a block to the pattern using a MatchableState for polymorphic matching.
     */
    public void addBlock(@Nonnull MatchableState matchable, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        this.pattern.put(pos, matchable);
        this.bounds = this.bounds == null ? new BoundingBox(pos) : this.bounds.encapsulate(pos);
    }

    /**
     * Returns an unmodifiable view of the pattern entries.
     * Keys are relative positions; values are matchable states.
     */
    @Nonnull
    public Map<BlockPos, MatchableState> getPattern() {
        return Collections.unmodifiableMap(this.pattern);
    }

    /** The box around all blocks of the pattern, relative to its center. */
    @Nonnull
    public BoundingBox getBounds() {
        return this.bounds == null ? new BoundingBox(BlockPos.ZERO) : this.bounds;
    }

    @Nonnull
    public Component getDisplayName() {
        return Component.translatable(this.registryName.toLanguageKey("structure", "name"));
    }

    /** The items it takes to build this, each kind once. */
    @Nonnull
    public List<ItemStack> getMaterials() {
        Map<Item, ItemStack> materials = new LinkedHashMap<>();
        for (MatchableState matchable : this.pattern.values()) {
            BlockState state = matchable.getDescriptiveState(0);
            Fluid fluid = state.getFluidState().getType();
            Item item = state.getBlock() instanceof LiquidBlock ? fluid.getBucket() : state.getBlock().asItem();
            if (item != Items.AIR) {
                materials.computeIfAbsent(item, key -> new ItemStack(key, 0)).grow(1);
            }
        }
        return new ArrayList<>(materials.values());
    }

    /** Builds this in the world, from bottom to top. */
    public void placeInWorld(@Nonnull Level level, @Nonnull BlockPos origin) {
        this.pattern.entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> entry.getKey().getY()))
                .filter(entry -> !entry.getValue().matches(level.getBlockState(origin.offset(entry.getKey()))))
                .forEach(entry -> level.setBlockAndUpdate(origin.offset(entry.getKey()),
                        entry.getValue().getDescriptiveState(0)));
    }

    /** Whether the whole area the pattern covers is loaded, so it can be checked. */
    public boolean isAreaLoaded(@Nonnull Level level, @Nonnull BlockPos origin) {
        BoundingBox box = getBounds();
        return level.hasChunksAt(origin.getX() + box.minX(), origin.getZ() + box.minZ(),
                origin.getX() + box.maxX(), origin.getZ() + box.maxZ());
    }

    /**
     * Returns a snapshot of the pattern as BlockPos → BlockState (at tick 0).
     * Useful for iteration when you need concrete states.
     */
    @Nonnull
    public Map<BlockPos, BlockState> getContents() {
        Map<BlockPos, BlockState> result = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, MatchableState> entry : this.pattern.entrySet()) {
            result.put(entry.getKey(), entry.getValue().getDescriptiveState(0));
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Check if this pattern matches at the given origin in the world.
     *
     * @param level  the world
     * @param origin the position to check the pattern against (center block)
     * @return true if all pattern blocks match at the given origin
     */
    public boolean matches(@Nonnull Level level, @Nonnull BlockPos origin) {
        for (Map.Entry<BlockPos, MatchableState> entry : this.pattern.entrySet()) {
            BlockPos worldPos = origin.offset(entry.getKey());
            BlockState worldState = level.getBlockState(worldPos);
            if (!entry.getValue().matches(worldState)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Get the matchable state at a relative position, or null if not defined.
     */
    @Nullable
    public MatchableState getMatchableAt(@Nonnull BlockPos relativePos) {
        return this.pattern.get(relativePos);
    }

    /**
     * Returns the number of blocks in this pattern.
     */
    public int size() {
        return this.pattern.size();
    }
}
