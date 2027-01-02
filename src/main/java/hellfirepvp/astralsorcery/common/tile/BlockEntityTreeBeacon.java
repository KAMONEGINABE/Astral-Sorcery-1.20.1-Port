package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.base.TreeType;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.starlight.IStarlightReceiver;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.tile.base.TileAreaOfInfluence;
import hellfirepvp.astralsorcery.common.util.data.RandomUtils;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.data.VectorUtils;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.level.SaplingGrowTreeEvent;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Replaces the blocks of trees that grow nearby by {@link BlockEntityTreeBeaconComponent echoes} of them,
 * and harvests those without using them up. Starlight makes it faster.
 */
public class BlockEntityTreeBeacon extends BlockEntityTick implements IStarlightReceiver, TileAreaOfInfluence {

    public static final Config CONFIG = new Config();

    private static final Random RAND = new Random();
    private static final Map<Level, Set<BlockPos>> LOADED_BEACONS = new WeakHashMap<>();
    private static boolean growingTree = false;

    /** Positions of the tree blocks that belong to this, and how likely each is to be harvested. */
    private final Map<BlockPos, Integer> treeComponents = new HashMap<>();
    private float starlight = 0F;

    public BlockEntityTreeBeacon(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.TREE_BEACON.get(), pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel level) {
            harvest(level);
        } else if (isClientSide()) {
            playEffects();
        }
    }

    // -------------------------------------------------------------------------
    // Harvesting
    // -------------------------------------------------------------------------

    private void harvest(@Nonnull ServerLevel level) {
        int cycles = Math.max(1, Mth.ceil(starlight * 0.8F));
        starlight = 0F;
        for (int i = 0; i < cycles && !treeComponents.isEmpty(); i++) {
            float filled = (float) treeComponents.size() / CONFIG.maxCount.get();
            if (RAND.nextFloat() < filled * 0.25F) {
                harvestRandomComponent(level);
            }
        }
    }

    private void harvestRandomComponent(@Nonnull ServerLevel level) {
        BlockPos pos = RandomUtils.getWeightedRandomEntry(treeComponents.keySet(), RAND, treeComponents::get);
        if (pos == null || !TileUtils.canEntityTickAt(level, pos)) return;
        if (!(level.getBlockEntity(pos) instanceof BlockEntityTreeBeaconComponent component)) {
            treeComponents.remove(pos);
            setChanged();
            return;
        }
        if (RAND.nextFloat() <= CONFIG.dropChance.get()) {
            dropHarvest(level, component);
            return;
        }
        int breakChance = CONFIG.breakChance.get();
        if (breakChance > 0 && RAND.nextInt(breakChance) == 0 && component.removeSelf()) {
            treeComponents.remove(pos);
            setChanged();
        }
        PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.BLOCK_HARVEST_DRAW, pos,
                getColor().getRGB(), worldPosition), level, worldPosition, 32);
    }

    private void dropHarvest(@Nonnull ServerLevel level, @Nonnull BlockEntityTreeBeaconComponent component) {
        LootParams.Builder loot = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(component.getBlockPos()))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .withLuck(2F);
        for (ItemStack drop : component.getFakedState().getDrops(loot)) {
            if (drop.isEmpty()) continue;
            ItemUtils.dropItemNaturally(level,
                    worldPosition.getX() + 0.5 + randomOffset(2F),
                    worldPosition.getY() + Math.abs(0.5 + randomOffset(2F)),
                    worldPosition.getZ() + 0.5 + randomOffset(2F), drop);
        }
    }

    private static float randomOffset(float max) {
        return (RAND.nextFloat() * 2F - 1F) * max;
    }

    @Override
    public void receiveStarlight(double amount, @Nullable ResourceLocation constellation) {
        boolean aevitas = ConstellationsAS.AEVITAS.getRegistryName().equals(constellation);
        starlight += (float) (Math.sqrt(amount) * (aevitas ? 1.4 : 1.0));
    }

    // -------------------------------------------------------------------------
    // Catching trees
    // -------------------------------------------------------------------------

    public static void onTreeGrow(@Nonnull SaplingGrowTreeEvent event) {
        if (growingTree || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        for (TreeType type : TreeType.values()) {
            if (!type.matches(state)) continue;
            BlockEntityTreeBeacon beacon = findClosest(level, pos);
            if (beacon != null) {
                event.setResult(Event.Result.DENY);
                beacon.catchTree(level, type, pos, event.getRandomSource());
            }
            return;
        }
    }

    @Nullable
    private static BlockEntityTreeBeacon findClosest(@Nonnull ServerLevel level, @Nonnull BlockPos treePos) {
        double range = CONFIG.range.get();
        return LOADED_BEACONS.getOrDefault(level, Collections.emptySet()).stream()
                .filter(pos -> pos.distSqr(treePos) < range * range)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(treePos)))
                .map(pos -> TileUtils.getTileAt(level, pos, BlockEntityTreeBeacon.class, false))
                .orElse(null);
    }

    private void catchTree(@Nonnull ServerLevel level, @Nonnull TreeType type, @Nonnull BlockPos treePos,
                           @Nonnull RandomSource random) {
        Map<BlockPos, BlockState> replaced;
        growingTree = true;
        try {
            replaced = type.growSilently(level, treePos, random);
        } finally {
            growingTree = false;
        }
        replaced.keySet().stream()
                .sorted(Comparator.comparingDouble(pos -> pos.distSqr(worldPosition)))
                .filter(pos -> !addComponent(level, pos))
                .forEach(pos -> level.markAndNotifyBlock(pos, level.getChunkAt(pos), replaced.get(pos),
                        level.getBlockState(pos), Block.UPDATE_ALL_IMMEDIATE, 512));
    }

    /** @return false if the block stays what it is */
    private boolean addComponent(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // Vines nearby would fall off, as the component can't hold them before it knows what it stands for
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        if (treeComponents.size() >= CONFIG.maxCount.get() || !TreeType.isPartOfTree(state)
                || !level.setBlock(pos, BlocksAS.TREE_BEACON_COMPONENT.get().defaultBlockState(), flags)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof BlockEntityTreeBeaconComponent component)) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            return true;
        }
        component.setFakedState(state);
        component.setTreeBeaconPos(worldPosition);
        component.setOverlayColor(getColor());
        treeComponents.put(pos, state.is(BlockTags.LOGS) ? CONFIG.logWeight.get() : CONFIG.leafWeight.get());
        setChanged();
        return true;
    }

    /** Turns the caught trees back into real ones. */
    public void releaseTrees() {
        Level level = getLevel();
        if (level == null) return;
        for (BlockPos pos : treeComponents.keySet()) {
            BlockEntityTreeBeaconComponent component =
                    TileUtils.getTileAt(level, pos, BlockEntityTreeBeaconComponent.class, true);
            if (component != null) {
                component.revert();
            }
        }
        treeComponents.clear();
    }

    public int getComponentCount() {
        return treeComponents.size();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (getLevel() instanceof ServerLevel level) {
            LOADED_BEACONS.computeIfAbsent(level, key -> new HashSet<>()).add(worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (getLevel() instanceof ServerLevel level && LOADED_BEACONS.containsKey(level)) {
            LOADED_BEACONS.get(level).remove(worldPosition);
        }
    }

    // -------------------------------------------------------------------------
    // Effects
    // -------------------------------------------------------------------------

    @Nonnull
    private static Color getColor() {
        return ConstellationsAS.AEVITAS.getConstellationColor();
    }

    @OnlyIn(Dist.CLIENT)
    private void playEffects() {
        Level level = getLevel();
        if (level == null) return;
        Color color = getColor();
        float radius = getRadius();
        int amount = Mth.floor(radius * Math.PI / 8);
        Vector3 center = new Vector3(worldPosition).add(0.5, 0.5, 0.5);
        for (int i = 0; i < amount; i++) {
            Vec3 at = VectorUtils.getRandomCirclePosition(center, Vector3.RotAxis.Y_AXIS, radius).toVec3()
                    .add(randomOffset(0.35F), randomOffset(0.35F), randomOffset(0.35F));
            EffectHelper.sparkle(at, color, 0.3F + RAND.nextFloat() * 0.1F, 30 + RAND.nextInt(20))
                    .setGravity(-0.0015F - RAND.nextFloat() * 0.001F);
        }
        for (int i = 0; i < Mth.ceil(amount * 1.5F); i++) {
            Vec3 offset = Vector3.random().normalize().multiply(RAND.nextFloat() * radius).toVec3();
            Vec3 at = Vec3.atLowerCornerOf(worldPosition).add(0.5 + offset.x, (0.5 + offset.y) * 0.75, 0.5 + offset.z);
            EffectHelper.sparkle(at, color, 0.2F + RAND.nextFloat() * 0.1F, 25 + RAND.nextInt(10))
                    .setGravity(RAND.nextBoolean() ? -0.0015F : 0F);
        }
        if (RAND.nextInt(20) == 0) {
            float night = DayTimeHelper.getCurrentDaytimeDistribution(level) * 0.8F;
            Vec3 at = Vec3.atBottomCenterOf(worldPosition)
                    .add(randomOffset(0.05F), 0.05 + randomOffset(0.05F), randomOffset(0.05F));
            EffectHelper.lightbeam(at, at.add(0, 7, 0), color, 1.5F, 64).setAlphaMultiplier(0.5F + 0.5F * night);
        }
    }

    @Override
    public Color getEffectColor() {
        return getColor();
    }

    @Nonnull
    @Override
    public Vec3 getEffectPosition() {
        return Vec3.atCenterOf(worldPosition);
    }

    @Override
    public float getRadius() {
        return CONFIG.range.get().floatValue();
    }

    @Override
    public boolean providesEffect() {
        return !isRemoved();
    }

    // -------------------------------------------------------------------------
    // Data
    // -------------------------------------------------------------------------

    @Override
    public void readSaveNBT(@Nonnull CompoundTag compound) {
        super.readSaveNBT(compound);
        starlight = compound.getFloat("starlight");
        treeComponents.clear();
        for (Tag entry : compound.getList("components", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) entry;
            treeComponents.put(NBTHelper.readBlockPosFromNBT(tag), tag.getInt("weight"));
        }
    }

    @Override
    public void writeSaveNBT(@Nonnull CompoundTag compound) {
        super.writeSaveNBT(compound);
        compound.putFloat("starlight", starlight);
        ListTag components = new ListTag();
        treeComponents.forEach((pos, weight) -> {
            CompoundTag tag = new CompoundTag();
            NBTHelper.writeBlockPosToNBT(pos, tag);
            tag.putInt("weight", weight);
            components.add(tag);
        });
        compound.put("components", components);
    }

    public static final class Config extends ConfigEntry {

        private ForgeConfigSpec.DoubleValue range;
        private ForgeConfigSpec.IntValue maxCount;
        private ForgeConfigSpec.DoubleValue dropChance;
        private ForgeConfigSpec.IntValue breakChance;
        private ForgeConfigSpec.IntValue logWeight;
        private ForgeConfigSpec.IntValue leafWeight;

        private Config() {
            super("tree_beacon");
        }

        @Override
        protected void createEntries(ForgeConfigSpec.Builder builder) {
            range = builder.comment("Radius of the tree beacon")
                    .defineInRange("range", 12.0, 3.0, 32.0);
            maxCount = builder.comment("Maximum number of tree blocks a tree beacon may take")
                    .defineInRange("maxCount", 450, 50, 1500);
            dropChance = builder.comment("Chance per harvest that it yields drops")
                    .defineInRange("dropChance", 0.15, 0.001, 1.0);
            breakChance = builder.comment("Chance per harvest that the block breaks (1 in this number). 0 = never")
                    .defineInRange("breakChance", 1000, 0, Integer.MAX_VALUE);
            logWeight = builder.comment("How likely logs are harvested, compared to leafWeight")
                    .defineInRange("logWeight", 2, 1, 200);
            leafWeight = builder.comment("How likely leaves and everything else are harvested, compared to logWeight")
                    .defineInRange("leafWeight", 1, 1, 200);
        }
    }
}
