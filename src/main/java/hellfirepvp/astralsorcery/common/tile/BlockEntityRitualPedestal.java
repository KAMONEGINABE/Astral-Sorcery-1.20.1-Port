package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.RitualEffects;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffect;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectProperties;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectRegistry;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectStatus;
import hellfirepvp.astralsorcery.common.constellation.world.CelestialHandler;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeTile;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalCalculations;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedCrystalBase;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.starlight.IStarlightReceiver;
import hellfirepvp.astralsorcery.common.starlight.StarlightGraph;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.tile.base.TileAreaOfInfluence;
import hellfirepvp.astralsorcery.common.util.PartialEffectExecutor;
import hellfirepvp.astralsorcery.common.util.RaytraceAssist;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.tile.TileInventoryFiltered;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Holds the attuned crystal of a ritual. Works as long as the structure around it is complete, with the
 * starlight the crystal collects itself and half of the matching starlight that is sent to it.
 * Starlight has floating marks appear around it. Lenses placed there that send light to the pedestal
 * enhance the ritual.
 */
public class BlockEntityRitualPedestal extends BlockEntityTick
        implements IStarlightReceiver, CrystalAttributeTile, TileAreaOfInfluence {

    public static final BlockPos RITUAL_ANCHOR_OFFSET = new BlockPos(0, 5, 0);
    public static final int MAX_MIRROR_COUNT = 5;
    /** Where lenses can be around the pedestal, and blocks that the Evorsio ritual is supposed to spare. */
    private static final List<BlockPos> CIRCLE_OFFSETS = createCircleOffsets();

    private static final int CHECK_INTERVAL = 20;
    private static final int WORK_ANIMATION_TIME = 64;
    private static final double BASE_COLLECTION_RATE = 1.3;
    private static final double STARLIGHT_COST = 12;
    private static final int EXECUTIONS_AT_FULL_POWER = 10;
    private static final double MIN_MIRROR_ANGLE = 30;
    private static final double MIN_MIRROR_DISTANCE_SQ = 3;

    private TileInventoryFiltered inventory = createInventory();
    @Nullable
    private UUID owner = null;
    @Nullable
    private BlockPos ritualLinkTo = null;
    private boolean working = false;
    /** Marks around the pedestal, and whether a lens that stands there enhances the ritual. */
    private final Map<BlockPos, Boolean> offsetMirrors = new HashMap<>();
    private final Map<BlockPos, BlockState> offsetConfigurations = new HashMap<>();

    private int workAnimation = 0;

    @Nullable
    private ConstellationEffect effect = null;
    private double collectedStarlight = 0;

    public BlockEntityRitualPedestal(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.RITUAL_PEDESTAL.get(), pos, state);
    }

    @Nonnull
    private static List<BlockPos> createCircleOffsets() {
        int[][] circle = {{4, 0}, {4, 1}, {3, 2}, {2, 3}, {1, 4}, {0, 4}, {-1, 4}, {-2, 3}, {-3, 2}, {-4, 1},
                {-4, 0}, {-4, -1}, {-3, -2}, {-2, -3}, {-1, -4}, {0, -4}, {1, -4}, {2, -3}, {3, -2}, {4, -1}};
        List<BlockPos> offsets = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int[] offset : circle) {
                offsets.add(new BlockPos(offset[0], y, offset[1]));
            }
        }
        return List.copyOf(offsets);
    }

    @Nonnull
    private TileInventoryFiltered createInventory() {
        return new TileInventoryFiltered(this, () -> 1, Direction.DOWN)
                .canInsert((slot, toAdd, existing) -> existing.isEmpty() && isRitualCrystal(toAdd))
                .canExtract((slot, amount, existing) -> !existing.isEmpty());
    }

    public static boolean isRitualCrystal(@Nonnull ItemStack stack) {
        return stack.getItem() instanceof ItemAttunedCrystalBase crystal
                && crystal.getAttunedConstellation(stack) != null;
    }

    // =========================================================================
    // Ritual
    // =========================================================================

    @Override
    public void tick() {
        super.tick();
        workAnimation = Mth.clamp(workAnimation + (working ? 1 : -1), 0, WORK_ANIMATION_TIME);
        if (getLevel() instanceof ServerLevel serverLevel) {
            tickServer(serverLevel);
        } else if (working) {
            RitualEffects.tickPedestal(this);
        }
    }

    private void tickServer(@Nonnull ServerLevel level) {
        updateLinkTile(level);
        if (getTicksExisted() % CHECK_INTERVAL == 0) {
            updateBlockConfigurations(level);
        }

        IWeakConstellation constellation = getRitualConstellation();
        CrystalAttributes attributes = getAttributes();
        boolean canWork = hasMultiblock() && constellation != null && attributes != null;
        if (effect != null && (!canWork || !effect.getConstellation().equals(constellation))) {
            effect = null;
            offsetMirrors.clear();
            collectedStarlight = 0;
        }
        if (canWork && effect == null) {
            effect = constellation.createRitualEffect();
        }
        if (working != (effect != null)) {
            working = effect != null;
            offsetMirrors.clear();
            markForUpdate();
        }
        if (effect == null || attributes == null) return;

        if (getTicksExisted() % CHECK_INTERVAL == 0) {
            updateMirrors(level);
        }
        if (doesSeeSky()) {
            collectStarlight(level, effect.getConstellation(), attributes);
        }
        if (collectedStarlight > 0) {
            doRitualEffect(level, effect, attributes);
            collectedStarlight = 0;
            setChanged();
        }
    }

    private void collectStarlight(@Nonnull ServerLevel level, @Nonnull IWeakConstellation constellation,
                                  @Nonnull CrystalAttributes attributes) {
        double distribution = CelestialHandler.getAttunementBonus(level, constellation.getRegistryName());
        collectedStarlight += BASE_COLLECTION_RATE
                * (0.25 + 0.75 * DayTimeHelper.getCurrentDaytimeDistribution(level))
                * CrystalCalculations.getCrystalCollectionRate(attributes)
                * distribution
                * (1 + 0.5 * SkyCollectionHelper.getSkyNoiseDistribution(level, worldPosition));
    }

    private void doRitualEffect(@Nonnull ServerLevel level, @Nonnull ConstellationEffect ritual,
                                @Nonnull CrystalAttributes attributes) {
        if (!ritual.getConfig().enabled.get()) return;
        BlockPos center = ritualLinkTo != null ? ritualLinkTo : worldPosition;
        ConstellationEffectProperties properties = createProperties(ritual);
        if (ritual instanceof ConstellationEffectStatus status) {
            status.runStatusEffect(level, center, properties);
            return;
        }
        if (ritual.needsChunkToBeLoaded() && !level.isLoaded(center)) return;

        double cost = STARLIGHT_COST
                * CrystalCalculations.getRitualCostReductionFactor(attributes, ritual.getConstellation())
                / Math.max(1, (getMirrorCount() - 1) * 0.33);
        double executions = Math.atan(collectedStarlight / cost * properties.getPotency() / 10)
                * EXECUTIONS_AT_FULL_POWER * properties.getEffectAmplifier();
        if (properties.isCorrupted()) {
            executions *= Math.max(level.random.nextDouble() * 1.4, 0.1);
        }
        new PartialEffectExecutor((float) executions)
                .executeAll(() -> ritual.playEffect(level, center, properties));
    }

    /** Range and strength the ritual has with the crystal and the lenses it has at the moment. */
    @Nonnull
    private ConstellationEffectProperties createProperties(@Nonnull ConstellationEffect ritual) {
        ConstellationEffectProperties properties = ritual.createProperties(getMirrorCount());
        IMinorConstellation trait = getRitualTrait();
        if (trait != null) {
            trait.affectConstellationEffect(properties);
        }
        CrystalAttributes attributes = getAttributes();
        if (attributes != null) {
            properties.multiplySize(
                    CrystalCalculations.getRitualEffectRangeFactor(attributes, ritual.getConstellation()));
        }
        return properties;
    }

    private void updateLinkTile(@Nonnull ServerLevel level) {
        BlockEntityRitualLink anchor = TileUtils.getTileAt(level, worldPosition.offset(RITUAL_ANCHOR_OFFSET),
                BlockEntityRitualLink.class, true);
        BlockPos link = anchor != null ? anchor.getLinkedTo() : null;
        if (!Objects.equals(link, ritualLinkTo)) {
            ritualLinkTo = link;
            markForUpdate();
        }
    }

    private void updateBlockConfigurations(@Nonnull ServerLevel level) {
        boolean changed = false;
        for (BlockPos offset : CIRCLE_OFFSETS) {
            BlockPos pos = worldPosition.offset(offset);
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            changed |= state.isAir() ? offsetConfigurations.remove(offset) != null
                    : !state.equals(offsetConfigurations.put(offset, state));
        }
        if (changed) {
            setChanged();
        }
    }

    // =========================================================================
    // Starlight and lenses
    // =========================================================================

    @Override
    public void receiveStarlight(double amount, @Nullable ResourceLocation constellation) {
        if (effect != null && effect.getConstellation().getRegistryName().equals(constellation)) {
            collectedStarlight += amount / 2;
            findNextMirror(effect.getConstellation());
        }
    }

    /** Lenses at the marks only count while their light reaches the pedestal. */
    private void updateMirrors(@Nonnull ServerLevel level) {
        StarlightGraph graph = WorldNetworkHandler.getOrCreate(level).getGraph();
        boolean changed = false;
        for (Map.Entry<BlockPos, Boolean> mirror : offsetMirrors.entrySet()) {
            boolean connected = graph.getLinksFrom(worldPosition.offset(mirror.getKey())).stream()
                    .anyMatch(link -> link.getTo().equals(worldPosition) && link.isOpen());
            changed |= mirror.setValue(connected) != connected;
        }
        if (changed) {
            markForUpdate();
        }
    }

    /** The marks are always at the same places for the same pedestal and constellation. */
    private void findNextMirror(@Nonnull IWeakConstellation constellation) {
        Level level = getLevel();
        if (level == null || offsetMirrors.size() >= MAX_MIRROR_COUNT) return;
        long seed = 3451968351053166105L | worldPosition.asLong() * 31L
                | (long) (constellation.getSimpleName().hashCode() * 31);
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 100; i++) {
            BlockPos offset = CIRCLE_OFFSETS.get(random.nextInt(CIRCLE_OFFSETS.size()));
            if (!offsetMirrors.containsKey(offset) && isFarFromMirrors(offset)
                    && new RaytraceAssist(worldPosition, worldPosition.offset(offset)).isClear(level)) {
                offsetMirrors.put(offset, false);
                markForUpdate();
                return;
            }
        }
    }

    private boolean isFarFromMirrors(@Nonnull BlockPos offset) {
        Vector3 from = new Vector3(0.5, 0.7, 0.5);
        Vector3 direction = new Vector3(offset).add(0.5, 0.5, 0.5).subtract(from);
        for (BlockPos mirror : offsetMirrors.keySet()) {
            Vector3 other = new Vector3(mirror).add(0.5, 0.5, 0.5);
            if (from.distanceSquared(other) <= MIN_MIRROR_DISTANCE_SQ
                    || Math.toDegrees(other.subtract(from).angle(direction)) <= MIN_MIRROR_ANGLE) {
                return false;
            }
        }
        return true;
    }

    // =========================================================================
    // State
    // =========================================================================

    @Nonnull
    @Override
    public PatternBlockArray getRequiredStructure() {
        return StructuresAS.getRitualPedestal();
    }

    @Nonnull
    @Override
    public BlockPos getLocationPos() {
        return getBlockPos();
    }

    public boolean isWorking() {
        return working;
    }

    /** From 0 to 1, rises slowly when the ritual starts. */
    public float getWorkProgress() {
        return (float) workAnimation / WORK_ANIMATION_TIME;
    }

    /** Marks relative to the pedestal, and whether a lens enhances the ritual from there. */
    @Nonnull
    public Map<BlockPos, Boolean> getMirrors() {
        return Collections.unmodifiableMap(offsetMirrors);
    }

    public int getMirrorCount() {
        return (int) offsetMirrors.values().stream().filter(connected -> connected).count();
    }

    /** Where the ritual takes place if not here. */
    @Nullable
    public BlockPos getRitualLinkTo() {
        return ritualLinkTo;
    }

    /** Blocks that stand around the pedestal. */
    @Nonnull
    public Set<BlockState> getConfiguredBlockStates() {
        return Set.copyOf(offsetConfigurations.values());
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        markForUpdate();
    }

    @Nullable
    public Player getOwner() {
        Level level = getLevel();
        return owner != null && level != null ? level.getPlayerByUUID(owner) : null;
    }

    @Nonnull
    public ItemStack getCurrentCrystal() {
        return inventory.getStackInSlot(0);
    }

    /**
     * Places the crystal, or takes out the one that is there if the stack is empty.
     *
     * @return what the player has afterwards
     */
    @Nonnull
    public ItemStack tryPlaceCrystal(@Nonnull ItemStack crystal) {
        ItemStack current = getCurrentCrystal();
        if (crystal.isEmpty()) {
            inventory.setStackInSlot(0, ItemStack.EMPTY);
            return current;
        }
        if (!current.isEmpty() || !isRitualCrystal(crystal)) {
            return crystal;
        }
        inventory.setStackInSlot(0, crystal.copyWithCount(1));
        return crystal.copyWithCount(crystal.getCount() - 1);
    }

    @Nullable
    public IWeakConstellation getRitualConstellation() {
        ItemStack crystal = getCurrentCrystal();
        return crystal.getItem() instanceof ConstellationItem item ? item.getAttunedConstellation(crystal) : null;
    }

    @Nullable
    public IMinorConstellation getRitualTrait() {
        ItemStack crystal = getCurrentCrystal();
        return crystal.getItem() instanceof ConstellationItem item ? item.getTraitConstellation(crystal) : null;
    }

    @Nullable
    @Override
    public CrystalAttributes getAttributes() {
        ItemStack crystal = getCurrentCrystal();
        return crystal.getItem() instanceof CrystalAttributeItem item ? item.getAttributes(crystal) : null;
    }

    @Override
    public void setAttributes(@Nullable CrystalAttributes attributes) {
        ItemStack crystal = getCurrentCrystal();
        if (crystal.getItem() instanceof CrystalAttributeItem item) {
            item.setAttributes(crystal, attributes);
            markForUpdate();
        }
    }

    // =========================================================================
    // Area preview
    // =========================================================================

    @Nullable
    @Override
    public Color getEffectColor() {
        IWeakConstellation constellation = getRitualConstellation();
        return constellation != null ? constellation.getConstellationColor() : null;
    }

    @Nonnull
    @Override
    public Vec3 getEffectPosition() {
        return Vec3.atCenterOf(ritualLinkTo != null ? ritualLinkTo : worldPosition);
    }

    @Override
    public float getRadius() {
        ConstellationEffect ritual = ConstellationEffectRegistry.createInstance(getRitualConstellation());
        return working && ritual != null ? (float) createProperties(ritual).getSize() * 1.3F : 0F;
    }

    @Override
    public boolean providesEffect() {
        return working && !isRemoved();
    }

    // =========================================================================
    // Inventory and NBT
    // =========================================================================

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (!remove && inventory.hasCapability(cap, side)) {
            return inventory.getCapability().cast();
        }
        return super.getCapability(cap, side);
    }

    @Nonnull
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3);
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        if (compound.contains("heldCrystal")) {
            // Pedestals from before the original ritual was restored
            inventory.setStackInSlot(0, ItemStack.of(compound.getCompound("heldCrystal")));
        } else {
            inventory = inventory.deserialize(compound.getCompound("inventory"));
        }
        owner = compound.hasUUID("ownerUUID") ? compound.getUUID("ownerUUID") : null;
        ritualLinkTo = NBTHelper.readFromSubTag(compound, "ritualLinkTo", NBTHelper::readBlockPosFromNBT);
        working = compound.getBoolean("working");
        offsetMirrors.clear();
        for (Tag stored : compound.getList("mirrors", Tag.TAG_COMPOUND)) {
            CompoundTag mirror = (CompoundTag) stored;
            offsetMirrors.put(NBTHelper.readBlockPosFromNBT(mirror), mirror.getBoolean("connect"));
        }
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("inventory", inventory.serialize());
        if (owner != null) {
            compound.putUUID("ownerUUID", owner);
        }
        BlockPos link = ritualLinkTo;
        if (link != null) {
            NBTHelper.setAsSubTag(compound, "ritualLinkTo", tag -> NBTHelper.writeBlockPosToNBT(link, tag));
        }
        compound.putBoolean("working", working);
        ListTag mirrors = new ListTag();
        offsetMirrors.forEach((offset, connected) -> {
            CompoundTag mirror = new CompoundTag();
            NBTHelper.writeBlockPosToNBT(offset, mirror);
            mirror.putBoolean("connect", connected);
            mirrors.add(mirror);
        });
        compound.put("mirrors", mirrors);
    }

    @Override
    public void readSaveNBT(@Nonnull CompoundTag compound) {
        super.readSaveNBT(compound);
        offsetConfigurations.clear();
        for (Tag stored : compound.getList("blockConfiguration", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) stored;
            offsetConfigurations.put(NBTHelper.readBlockPosFromNBT(block), NbtUtils.readBlockState(
                    BuiltInRegistries.BLOCK.asLookup(), block.getCompound("state")));
        }
        effect = working ? ConstellationEffectRegistry.createInstance(getRitualConstellation()) : null;
        if (effect != null) {
            effect.readFromNBT(compound.getCompound("effect"));
        }
    }

    @Override
    public void writeSaveNBT(@Nonnull CompoundTag compound) {
        super.writeSaveNBT(compound);
        ListTag blocks = new ListTag();
        offsetConfigurations.forEach((offset, state) -> {
            CompoundTag block = new CompoundTag();
            NBTHelper.writeBlockPosToNBT(offset, block);
            block.put("state", NbtUtils.writeBlockState(state));
            blocks.add(block);
        });
        compound.put("blockConfiguration", blocks);
        if (effect != null) {
            CompoundTag data = new CompoundTag();
            effect.writeToNBT(data);
            compound.put("effect", data);
        }
    }
}
