package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.auxiliary.link.LinkableTileEntity;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeTile;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.item.lens.ItemColoredLens.LensColor;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.starlight.StarlightGraph;
import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.PartialEffectExecutor;
import hellfirepvp.astralsorcery.common.util.RaytraceAssist;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A lens passes the starlight it gets on to the block it is linked to. With a colored lens on it,
 * it uses up a part of that starlight to affect what is in its beams.
 */
public class BlockEntityLens extends BlockEntityTick implements LinkableTileEntity, CrystalAttributeTile {

    private static final float EFFECT_MULTIPLIER = 1.4F;
    private static final int BEAM_INTERVAL = 40;

    @Nullable
    private CrystalAttributes attributes = null;
    @Nullable
    private LensColor lensColor = null;
    @Nonnull
    private final List<BlockPos> linkedPositions = new ArrayList<>();
    private float accumulatedStarlight = 0F;
    /** Where the beams of a colored lens that affects blocks end at the moment. */
    @Nonnull
    private List<BlockPos> beamEnds = List.of();
    /** Crystal that older versions allowed to put into a lens. */
    @Nonnull
    private ItemStack oldCrystal = ItemStack.EMPTY;

    public BlockEntityLens(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        this(BlockEntityTypesAS.LENS.get(), pos, state);
    }

    protected BlockEntityLens(@Nonnull BlockEntityType<?> type, @Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(type, pos, state);
    }

    /** Whether a new link replaces the one before. */
    protected boolean isSingleLink() {
        return true;
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        if (network == null) return;
        updateNetwork();
        linkedPositions.forEach(pos -> network.addLink(getBlockPos(), pos));
        if (!oldCrystal.isEmpty()) {
            Block.popResource(network.getLevel(), getBlockPos(), oldCrystal);
            oldCrystal = ItemStack.EMPTY;
            setChanged();
        }
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        LensColor color = lensColor;
        if (level == null || color == null) return;
        if (level.isClientSide()) {
            playColorEffects(level, color);
        } else {
            doColorEffects(level, color);
        }
    }

    /** Called when starlight passes, with the part of it that the colored lens uses up. */
    public void transmissionTick(float starlight) {
        accumulatedStarlight += starlight;
    }

    private void doColorEffects(@Nonnull Level level, @Nonnull LensColor color) {
        float strength = accumulatedStarlight * EFFECT_MULTIPLIER;
        accumulatedStarlight = 0F;
        List<BlockPos> ends = new ArrayList<>();
        if (strength > 0F) {
            for (BlockPos linked : List.copyOf(linkedPositions)) {
                affectBeam(level, color, linked, strength / linkedPositions.size(), ends);
            }
        }
        if (!ends.equals(beamEnds)) {
            beamEnds = ends;
            markForUpdate();
        }
    }

    private void affectBeam(@Nonnull Level level, @Nonnull LensColor color, @Nonnull BlockPos linked,
                            float strength, @Nonnull List<BlockPos> ends) {
        PartialEffectExecutor executor = new PartialEffectExecutor(strength);
        RaytraceAssist ray = new RaytraceAssist(getBlockPos(), linked).includeEndPoint();
        if (color.getTargetType().doBlockInteraction()) {
            BlockPos hit = ray.isClear(level) ? null : ray.positionHit();
            if (hit != null) {
                color.blockInBeam(level, hit, level.getBlockState(hit), executor);
            }
            ends.add(hit != null ? hit : linked);
        }
        if (color.getTargetType().doEntityInteraction()) {
            executor.reset();
            ray.setCollectEntities(0.5);
            ray.isClear(level);
            Vec3 from = Vec3.atCenterOf(getBlockPos());
            Vec3 to = Vec3.atCenterOf(linked);
            for (Entity entity : ray.collectedEntities(level)) {
                color.entityInBeam(level, from, to, entity, executor);
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void playColorEffects(@Nonnull Level level, @Nonnull LensColor color) {
        RandomSource random = level.random;
        Vec3 corner = Vec3.atLowerCornerOf(getBlockPos());
        EffectHelper.sparkle(corner.add(0.2 + random.nextFloat() * 0.6, 0.2 + random.nextFloat() * 0.6,
                0.2 + random.nextFloat() * 0.6), color.getBeamColor(), 0.1F + random.nextFloat() * 0.1F, 25);
        if (getTicksExisted() % BEAM_INTERVAL == 0) {
            for (BlockPos end : beamEnds) {
                EffectHelper.starlightLinkBeam(Vec3.atCenterOf(getBlockPos()), Vec3.atCenterOf(end),
                        color.getBeamColor());
            }
        }
    }

    @Nullable
    @Override
    public CrystalAttributes getAttributes() {
        return attributes;
    }

    @Override
    public void setAttributes(@Nullable CrystalAttributes attributes) {
        this.attributes = attributes;
        markForUpdate();
    }

    // ========================================================================
    // Colored lens
    // ========================================================================

    @Nullable
    public LensColor getLensColor() {
        return lensColor;
    }

    /** @return the color that was there before */
    @Nullable
    public LensColor setLensColor(@Nullable LensColor color) {
        LensColor previous = lensColor;
        if (previous != color) {
            lensColor = color;
            beamEnds = List.of();
            updateNetwork();
            markForUpdate();
        }
        return previous;
    }

    /** Tint of the beams, null without a colored lens. */
    @Nullable
    public Color getBeamColor() {
        LensColor color = lensColor;
        return color != null ? color.getBeamColor() : null;
    }

    private void updateNetwork() {
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        LensColor color = lensColor;
        if (network != null) {
            network.updateLens(getBlockPos(), color == null ? new StarlightGraph.LensEntry(0F, false)
                    : new StarlightGraph.LensEntry(color.getFlowMultiplier(), color.ignoresBlocks()));
        }
    }

    // ========================================================================
    // Links
    // ========================================================================

    @Nullable
    @Override
    public Level getLinkWorld() {
        return getLevel();
    }

    @Nonnull
    @Override
    public BlockPos getLinkPos() {
        return getBlockPos();
    }

    @Nonnull
    @Override
    public Component getUnLocalizedDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public boolean doesAcceptLinks() {
        return true;
    }

    @Override
    public boolean tryLinkBlock(@Nonnull Player player, @Nonnull BlockPos other) {
        return !linkedPositions.contains(other) && StarlightNetworkHelper.isInLinkRange(getBlockPos(), other);
    }

    @Override
    public void onBlockLinkCreate(@Nonnull Player player, @Nonnull BlockPos other) {
        if (isSingleLink()) {
            List.copyOf(linkedPositions).forEach(linked -> tryUnlink(player, linked));
        }
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.addLink(getBlockPos(), other);
        }
        linkedPositions.add(other.immutable());
        markForUpdate();
    }

    @Override
    public boolean tryUnlink(@Nonnull Player player, @Nonnull BlockPos other) {
        if (!linkedPositions.remove(other)) return false;
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.removeLink(getBlockPos(), other);
        }
        markForUpdate();
        return true;
    }

    @Override
    public boolean tryLinkEntity(@Nonnull Player player, @Nonnull Entity entity) {
        return false;
    }

    @Override
    public void onEntityLinkCreate(@Nonnull Player player, @Nonnull Entity entity) {}

    @Nonnull
    @Override
    public List<BlockPos> getLinkedPositions() {
        return Collections.unmodifiableList(linkedPositions);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        WorldNetworkHandler network = isChunkUnloaded() ? null : StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.removeNode(getBlockPos());
        }
    }

    // ========================================================================
    // NBT
    // ========================================================================

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        attributes = CrystalAttributes.getCrystalAttributes(compound);
        lensColor = LensColor.byName(compound.getString("colorType"));
        linkedPositions.clear();
        linkedPositions.addAll(readPositions(compound, "linkedTargets"));
        beamEnds = readPositions(compound, "beamEnds");
        oldCrystal = ItemStack.of(compound.getCompound("heldCrystal"));
        if (lensColor == null) {
            readOldLensColor(compound);
        }
    }

    /** Older versions stored the id of the color on lenses, and the item of the colored lens on prisms. */
    private void readOldLensColor(@Nonnull CompoundTag compound) {
        String id = compound.contains("insertedLens") ? compound.getCompound("insertedLens").getString("id")
                : compound.getString("colorOverlay");
        lensColor = LensColor.byName(id.substring(id.indexOf(':') + 1).replace("colored_lens_", ""));
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        CrystalAttributes attr = attributes;
        if (attr != null) {
            attr.store(compound);
        }
        LensColor color = lensColor;
        if (color != null) {
            compound.putString("colorType", color.getSerializedName());
        }
        compound.put("linkedTargets", writePositions(linkedPositions));
        compound.put("beamEnds", writePositions(beamEnds));
        if (!oldCrystal.isEmpty()) {
            compound.put("heldCrystal", oldCrystal.save(new CompoundTag()));
        }
    }

    @Nonnull
    private static List<BlockPos> readPositions(@Nonnull CompoundTag compound, @Nonnull String key) {
        ListTag list = compound.getList(key, Tag.TAG_COMPOUND);
        List<BlockPos> positions = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            positions.add(NbtUtils.readBlockPos(list.getCompound(i)));
        }
        return positions;
    }

    @Nonnull
    private static ListTag writePositions(@Nonnull List<BlockPos> positions) {
        ListTag list = new ListTag();
        positions.forEach(pos -> list.add(NbtUtils.writeBlockPos(pos)));
        return list;
    }
}
