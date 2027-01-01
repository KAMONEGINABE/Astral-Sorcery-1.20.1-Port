package hellfirepvp.astralsorcery.common.constellation.effect;

import com.mojang.datafixers.util.Either;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockPositionGenerator;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** A ritual that looks for positions around it, and remembers those it can use. */
public abstract class PositionListEffect<T extends PositionListEffect.Entry> extends ConstellationEffect {

    /** Blocks above this height don't belong to the structure, but there may be something on top of it. */
    private static final int STRUCTURE_HEIGHT = 3;
    private static final int KEPT_FREE_ABOVE_STRUCTURE = 4;

    private final int maxAmount;
    private final BlockPositionGenerator generator;
    private final List<T> elements = new ArrayList<>();
    private boolean checksRitual = false;
    private boolean isLinkedRitual = false;

    protected PositionListEffect(@Nonnull IWeakConstellation constellation, int maxAmount,
                                 @Nonnull BlockPositionGenerator generator) {
        super(constellation);
        this.maxAmount = maxAmount;
        this.generator = generator;
    }

    /** Leaves alone the blocks of the ritual itself. */
    protected void excludeRitualPositions() {
        excludeRitual(pos -> isLinkedRitual ? !pos.equals(BlockPos.ZERO)
                : !pos.equals(BlockEntityRitualPedestal.RITUAL_ANCHOR_OFFSET)
                        && (pos.getY() >= STRUCTURE_HEIGHT || !isAtStructure(pos)));
    }

    /** Leaves alone everything below and above the ritual. */
    protected void excludeRitualColumn() {
        excludeRitual(pos -> isLinkedRitual ? pos.getX() != 0 || pos.getZ() != 0
                : !isPartOfStructure(new BlockPos(pos.getX(), -1, pos.getZ())));
    }

    private void excludeRitual(@Nonnull Predicate<BlockPos> filter) {
        setChunkNeedsToBeLoaded();
        checksRitual = true;
        generator.andFilter(filter);
    }

    protected void selectSphericalPositions() {
        generator.andFilter((pos, radius) -> pos.distSqr(BlockPos.ZERO) <= radius * radius);
    }

    private static boolean isAtStructure(@Nonnull BlockPos pos) {
        for (int down = 0; down <= KEPT_FREE_ABOVE_STRUCTURE; down++) {
            if (isPartOfStructure(pos.below(down))) return true;
        }
        return false;
    }

    private static boolean isPartOfStructure(@Nonnull BlockPos pos) {
        return StructuresAS.getRitualPedestal().getMatchableAt(pos) != null;
    }

    /** Ritual takes place at a ritual anchor, so there is no pedestal around it. */
    protected boolean isLinkedRitual() {
        return isLinkedRitual;
    }

    /** @return null if the ritual can't use this position */
    @Nullable
    protected abstract T createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos);

    /** @return null to forget the element when the world is loaded again */
    @Nullable
    protected abstract T recreateElement(@Nonnull BlockPos pos);

    protected int getCount() {
        return elements.size();
    }

    /** More likely to return one the more the ritual already found. */
    @Nullable
    protected T getRandomElementChanced() {
        if (elements.isEmpty()) return null;
        float free = 1F - (float) getCount() / maxAmount;
        float chance = 0.1F / (free / 2F + 0.1F);
        return RAND.nextFloat() < chance ? elements.get(RAND.nextInt(elements.size())) : null;
    }

    protected void removeElement(@Nonnull T element) {
        elements.removeIf(e -> e.getPos().equals(element.getPos()));
    }

    @Nonnull
    protected Either<T, BlockPos> peekNewPosition(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                                  @Nonnull ConstellationEffectProperties properties) {
        return peekNewPosition(level, pos, properties, generator);
    }

    /** Looks at one position around the ritual. Returns only the position if the ritual can't use it. */
    @Nonnull
    protected Either<T, BlockPos> peekNewPosition(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                                  @Nonnull ConstellationEffectProperties properties,
                                                  @Nonnull BlockPositionGenerator usedGenerator) {
        if (checksRitual && level.isLoaded(pos)) {
            isLinkedRitual = level.getBlockEntity(pos) instanceof BlockEntityRitualLink;
        }
        BlockPos offset = usedGenerator.generateNextPosition(new Vector3(0.5, 0.5, 0.5), properties.getSize());
        if (offset == null) return Either.right(pos);
        BlockPos at = pos.offset(offset);
        if (getCount() >= maxAmount || !level.isInWorldBounds(at) || !level.isLoaded(at)) {
            return Either.right(at);
        }
        T element = createElement(level, at);
        return element != null ? Either.left(element) : Either.right(at);
    }

    /** Remembers the position if the ritual can use it. */
    @Nonnull
    protected Either<T, BlockPos> findNewPosition(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                                  @Nonnull ConstellationEffectProperties properties) {
        return peekNewPosition(level, pos, properties).ifLeft(element -> {
            if (elements.stream().noneMatch(e -> e.getPos().equals(element.getPos()))) {
                elements.add(element);
            }
        });
    }

    @Override
    public void readFromNBT(@Nonnull CompoundTag tag) {
        elements.clear();
        for (Tag stored : tag.getList("elements", Tag.TAG_COMPOUND)) {
            CompoundTag data = (CompoundTag) stored;
            T element = recreateElement(NBTHelper.readBlockPosFromNBT(data));
            if (element != null) {
                element.readFromNBT(data);
                elements.add(element);
            }
        }
    }

    @Override
    public void writeToNBT(@Nonnull CompoundTag tag) {
        ListTag list = new ListTag();
        for (T element : elements) {
            CompoundTag data = new CompoundTag();
            NBTHelper.writeBlockPosToNBT(element.getPos(), data);
            element.writeToNBT(data);
            list.add(data);
        }
        tag.put("elements", list);
    }

    /** A position the ritual uses. */
    public static class Entry {

        private final BlockPos pos;

        public Entry(@Nonnull BlockPos pos) {
            this.pos = pos.immutable();
        }

        @Nonnull
        public BlockPos getPos() {
            return pos;
        }

        protected void readFromNBT(@Nonnull CompoundTag tag) {}

        protected void writeToNBT(@Nonnull CompoundTag tag) {}
    }

    /** Settings of rituals that remember positions. */
    public static class CountConfig extends Config {

        private final int defaultMaxAmount;

        public ForgeConfigSpec.IntValue maxAmount;

        public CountConfig(@Nonnull String name, double defaultRange, double defaultRangePerLens,
                           int defaultMaxAmount) {
            super(name, defaultRange, defaultRangePerLens);
            this.defaultMaxAmount = defaultMaxAmount;
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            maxAmount = builder.comment("Amount of blocks this ritual will try to capture at most")
                    .defineInRange("maxAmount", defaultMaxAmount, 1, 2048);
        }
    }
}
