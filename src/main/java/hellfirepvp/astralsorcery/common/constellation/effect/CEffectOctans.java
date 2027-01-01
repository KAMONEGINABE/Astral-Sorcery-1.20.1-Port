package hellfirepvp.astralsorcery.common.constellation.effect;

import com.mojang.datafixers.util.Either;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomPositionGenerator;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Fishes in the open water around it. Corrupted, it floods the area. */
public class CEffectOctans extends PositionListEffect<CEffectOctans.FishingSpot> {

    /** The area the structure of the pedestal stays dry in, when the ritual floods everything else. */
    private static final int DRY_RADIUS = 5;
    private static final float TREASURE_CHANCE = 0.1F;

    public static final OctansConfig CONFIG = new OctansConfig();

    private boolean flooding = false;

    public CEffectOctans() {
        super(ConstellationsAS.OCTANS, CONFIG.maxAmount.get(), new BlockRandomPositionGenerator());
        excludeRitualColumn();
    }

    @Nullable
    @Override
    protected FishingSpot createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        if (flooding) return new FishingSpot(pos);
        BlockPos surface = getSurface(level, pos);
        return isWater(level, pos, surface) ? new FishingSpot(surface) : null;
    }

    @Nonnull
    @Override
    protected FishingSpot recreateElement(@Nonnull BlockPos pos) {
        return new FishingSpot(pos);
    }

    @Nonnull
    private static BlockPos getSurface(@Nonnull Level level, @Nonnull BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).below();
    }

    private static boolean isWater(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockPos surface) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.BUBBLE_COLUMN) || state.getBlock() instanceof LiquidBlock
                && state.getFluidState().is(FluidTags.WATER) && state.getFluidState().isSource()
                && level.isEmptyBlock(surface.above());
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        if (properties.isCorrupted()) {
            flood(level, pos, properties);
            return;
        }
        FishingSpot spot = getRandomElementChanced();
        if (spot != null && TileUtils.canEntityTickAt(level, spot.getPos())) {
            if (!isWater(level, spot.getPos(), getSurface(level, spot.getPos()))) {
                removeElement(spot);
            } else {
                sendConstellationPing(level, spot.getPos());
                if (spot.count()) {
                    dropCatch(level, spot.getPos());
                }
            }
        }
        findNewPosition(level, pos, properties)
                .ifRight(at -> sendConstellationPing(level, level.isLoaded(at) ? getSurface(level, at) : at));
    }

    private void flood(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                       @Nonnull ConstellationEffectProperties properties) {
        flooding = true;
        Either<FishingSpot, BlockPos> spot = peekNewPosition(level, pos, properties);
        flooding = false;
        spot.ifLeft(entry -> {
            BlockPos at = entry.getPos();
            BlockPos offset = at.subtract(pos);
            BlockState state = level.getBlockState(at);
            if (state.isAir()) {
                if ((isLinkedRitual() || Math.abs(offset.getX()) > DRY_RADIUS || Math.abs(offset.getZ()) > DRY_RADIUS
                        || offset.getY() < 0) && !level.dimensionType().ultraWarm()
                        && level.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState())) {
                    for (int i = 0; i < 3; i++) {
                        dropCatch(level, at);
                    }
                }
            } else if (state.is(Blocks.WATER)) {
                if (RAND.nextInt(100) == 0) {
                    dropCatch(level, at);
                }
            } else if (BlockUtils.isFluidBlock(state)) {
                level.setBlockAndUpdate(at, Blocks.SAND.defaultBlockState());
            } else if (state.is(Blocks.BUBBLE_COLUMN) && RAND.nextInt(70) == 0) {
                dropCatch(level, at);
            }
        });
    }

    private static void dropCatch(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.enchant(Enchantments.FISHING_LUCK, 2);
        LootTable table = level.getServer().getLootData().getLootTable(
                RAND.nextFloat() < TREASURE_CHANCE ? BuiltInLootTables.FISHING_TREASURE
                        : BuiltInLootTables.FISHING_FISH);
        LootParams params = new LootParams.Builder(level)
                .withLuck(RAND.nextInt(2) * RAND.nextFloat())
                .withParameter(LootContextParams.TOOL, rod)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.FISHING);
        for (ItemStack loot : table.getRandomItems(params)) {
            ItemEntity item = ItemUtils.dropItemNaturally(level,
                    pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, loot);
            if (item != null) {
                Vec3 motion = item.getDeltaMovement();
                item.setDeltaMovement(motion.x, Math.abs(motion.y), motion.z);
            }
        }
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    /** Water in which something bites every now and then. */
    protected static class FishingSpot extends Entry {

        private int counter = 0;
        private int maxCount = 1;

        FishingSpot(@Nonnull BlockPos pos) {
            super(pos);
        }

        /** @return true if something took the bait */
        private boolean count() {
            if (++counter < maxCount) return false;
            int min = Math.min(CONFIG.minFishTickTime.get(), CONFIG.maxFishTickTime.get());
            int max = Math.max(CONFIG.minFishTickTime.get(), CONFIG.maxFishTickTime.get());
            counter = 0;
            maxCount = min + RAND.nextInt(max - min + 1);
            return true;
        }

        @Override
        protected void readFromNBT(@Nonnull CompoundTag tag) {
            counter = tag.getInt("counter");
            maxCount = tag.getInt("maxCount");
        }

        @Override
        protected void writeToNBT(@Nonnull CompoundTag tag) {
            tag.putInt("counter", counter);
            tag.putInt("maxCount", maxCount);
        }
    }

    public static class OctansConfig extends CountConfig {

        public ForgeConfigSpec.IntValue minFishTickTime;
        public ForgeConfigSpec.IntValue maxFishTickTime;

        OctansConfig() {
            super("octans", 8, 1, 64);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            minFishTickTime = builder.comment("Minimum time until the ritual may catch a fish. "
                            + "Passes faster the more starlight the ritual has.")
                    .defineInRange("minFishTickTime", 20, 5, 1_000_000);
            maxFishTickTime = builder.comment("Maximum time until the ritual may catch a fish. "
                            + "Passes faster the more starlight the ritual has.")
                    .defineInRange("maxFishTickTime", 60, 10, 1_000_000);
        }
    }
}
