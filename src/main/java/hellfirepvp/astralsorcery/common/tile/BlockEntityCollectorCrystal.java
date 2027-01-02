package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.CrystalEffects;
import hellfirepvp.astralsorcery.common.auxiliary.link.LinkableTileEntity;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.ConstellationTile;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeTile;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Block entity for Collector Crystals.
 * Collects starlight from the sky and transmits it to linked receivers via the starlight network.
 * Crystal quality is stored as {@link CrystalAttributes} and applied via the property modifier chain.
 *
 * <p>1.16 → 1.20: TileEntity → BlockEntity, tick via BlockEntityTicker pattern,
 * ResourceLocation for constellation keying, world.canSeeSky → level.canSeeSky.</p>
 */
public class BlockEntityCollectorCrystal extends BlockEntityTick
        implements LinkableTileEntity,
                   CrystalAttributeTile, ConstellationTile {

    /**
     * Liquid starlight positions for the PatternEnhancedCollectorCrystal multiblock,
     * relative to the collector crystal. Used both for structure matching and client effects.
     */
    public static final BlockPos[] OFFSETS_LIQUID_STARLIGHT = new BlockPos[] {
        new BlockPos(-1, -4, -1), new BlockPos(0, -4, -1), new BlockPos(1, -4, -1),
        new BlockPos(1, -4,  0), new BlockPos(1, -4,  1), new BlockPos(0, -4,  1),
        new BlockPos(-1, -4,  1), new BlockPos(-1, -4,  0),
    };

    @Nonnull
    private final List<BlockPos> linkedTargets = new ArrayList<>();

    @Nullable
    private CrystalAttributes crystalAttributes = null;

    @Nullable
    private IWeakConstellation constellationType = null;

    @Nullable
    private IMinorConstellation constellationTrait = null;

    @Nullable
    private UUID playerUUID = null;

    private boolean celestial = false;

    public BlockEntityCollectorCrystal(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.COLLECTOR_CRYSTAL.get(), pos, state);
    }

    protected BlockEntityCollectorCrystal(@Nonnull BlockEntityType<?> type,
                                          @Nonnull BlockPos pos,
                                          @Nonnull BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.updateSource(this);
            linkedTargets.forEach(pos -> network.addLink(getBlockPos(), pos));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!isClientSide()) {
            doesSeeSky();
            hasMultiblock();
        } else {
            CrystalEffects.playCollector(this);
        }
    }

    @Nullable
    @Override
    public PatternBlockArray getRequiredStructure() {
        return celestial ? StructuresAS.getEnhancedCollectorCrystal() : null;
    }

    /**
     * Returns true when this is a celestial collector crystal with its enhancement
     * multiblock fully built, which depends less on the time of day.
     */
    public boolean isEnhanced() {
        return celestial && hasMultiblock();
    }

    // ========================================================================
    // CrystalAttributeTile
    // ========================================================================

    @Nullable
    @Override
    public CrystalAttributes getAttributes() {
        return crystalAttributes;
    }

    @Override
    public void setAttributes(@Nullable CrystalAttributes attributes) {
        this.crystalAttributes = attributes;
        markForUpdate();
    }

    // ========================================================================
    // ConstellationTile
    // ========================================================================

    @Nullable
    @Override
    public IWeakConstellation getAttunedConstellation() {
        return constellationType;
    }

    @Override
    public boolean setAttunedConstellation(@Nullable IWeakConstellation cst) {
        this.constellationType = cst;
        markForUpdate();
        return true;
    }

    @Nullable
    @Override
    public IMinorConstellation getTraitConstellation() {
        return constellationTrait;
    }

    @Override
    public boolean setTraitConstellation(@Nullable IMinorConstellation cst) {
        this.constellationTrait = cst;
        markForUpdate();
        return true;
    }

    // ========================================================================
    // Public API
    // ========================================================================

    public void setCelestial(boolean celestial) {
        this.celestial = celestial;
        setChanged();
    }

    /**
     * Sets the owning player UUID and celestial flag, called when the crystal is placed
     * by a player (e.g., via the wand interaction).
     */
    public void updateData(@Nullable UUID playerUUID, boolean celestial) {
        this.playerUUID = playerUUID;
        setCelestial(celestial);
        markForUpdate();
    }

    @Nullable
    public UUID getPlayerUUID() {
        return playerUUID;
    }

    /** Whether a player placed this. Other crystals link themselves to altars below them. */
    public boolean isPlayerMade() {
        return playerUUID != null;
    }

    public int getConstellationColor() {
        IWeakConstellation ct = constellationType;
        if (ct != null) {
            return ct.getConstellationColor().getRGB();
        }
        return celestial ? 0x4488DD : 0xAAAAFF;
    }

    public boolean isCelestial() {
        return celestial;
    }

    // ========================================================================
    // LinkableTileEntity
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
        return false;
    }

    @Override
    public boolean tryLinkBlock(@Nonnull Player player, @Nonnull BlockPos other) {
        return !linkedTargets.contains(other) && StarlightNetworkHelper.isInLinkRange(getBlockPos(), other);
    }

    @Override
    public void onBlockLinkCreate(@Nonnull Player player, @Nonnull BlockPos other) {
        WorldNetworkHandler network = StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.addLink(getBlockPos(), other);
        }
        linkedTargets.add(other.immutable());
        markForUpdate();
    }

    @Override
    public boolean tryUnlink(@Nonnull Player player, @Nonnull BlockPos other) {
        if (!linkedTargets.remove(other)) return false;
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
        return Collections.unmodifiableList(linkedTargets);
    }

    // ========================================================================
    // Lifecycle
    // ========================================================================

    @Override
    public void setRemoved() {
        super.setRemoved();
        WorldNetworkHandler network = isChunkUnloaded() ? null : StarlightNetworkHelper.getHandler(getLevel());
        if (network != null) {
            network.removeNode(getBlockPos());
        }
    }

    // ========================================================================
    // NBT serialization
    // ========================================================================

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);

        this.crystalAttributes = CrystalAttributes.getCrystalAttributes(compound);

        this.constellationType = null;
        this.constellationTrait = null;
        if (compound.contains("constellation")) {
            ResourceLocation cstKey = ResourceLocation.tryParse(compound.getString("constellation"));
            IConstellation cst = cstKey != null ? ConstellationRegistry.getConstellation(cstKey) : null;
            this.constellationType = cst instanceof IWeakConstellation wc ? wc : null;
        }
        if (compound.contains("trait")) {
            ResourceLocation traitKey = ResourceLocation.tryParse(compound.getString("trait"));
            IConstellation cst = traitKey != null ? ConstellationRegistry.getConstellation(traitKey) : null;
            this.constellationTrait = cst instanceof IMinorConstellation mc ? mc : null;
        }

        this.celestial = compound.getBoolean("celestial");
        this.playerUUID = compound.hasUUID("playerUUID") ? compound.getUUID("playerUUID") : null;

        this.linkedTargets.clear();
        if (compound.contains("linkedTargets")) {
            ListTag list = compound.getList("linkedTargets", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                linkedTargets.add(NbtUtils.readBlockPos(list.getCompound(i)));
            }
        }
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);

        if (crystalAttributes != null) {
            crystalAttributes.store(compound);
        }
        IWeakConstellation ct2 = constellationType;
        if (ct2 != null) {
            compound.putString("constellation", ct2.getRegistryName().toString());
        }
        IMinorConstellation ctr = constellationTrait;
        if (ctr != null) {
            compound.putString("trait", ctr.getRegistryName().toString());
        }
        compound.putBoolean("celestial", celestial);
        if (playerUUID != null) {
            compound.putUUID("playerUUID", playerUUID);
        }

        ListTag list = new ListTag();
        for (BlockPos pos : linkedTargets) {
            list.add(NbtUtils.writeBlockPos(pos));
        }
        compound.put("linkedTargets", list);
    }
}
