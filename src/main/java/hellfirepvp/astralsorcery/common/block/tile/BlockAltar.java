package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The Starlight Crafting Altar — the mod's primary crafting device.
 * Has 4 tiers: Discovery, Attunement, Constellation, Radiance.
 * The tier is stored as a block state property.
 *
 * <p>1.16 -> 1.20 changes:
 * Block.Properties.create -> Block.Properties.of,
 * Material.ROCK removed,
 * IStringSerializable -> StringRepresentable,
 * VoxelShapes unchanged,
 * ActionResultType -> InteractionResult,
 * PlayerEntity -> Player,
 * IBlockReader -> BlockGetter,
 * ISelectionContext -> CollisionContext,
 * BlockRayTraceResult -> BlockHitResult</p>
 */
public class BlockAltar extends BlockEntityBlock {

    public static final EnumProperty<AltarType> ALTAR_TYPE = EnumProperty.create("altar_type", AltarType.class);

    private static final VoxelShape SHAPE_DISCOVERY = Shapes.or(
            Block.box(2, 0, 2, 14, 2, 14),
            Block.box(4, 2, 4, 12, 9.5, 12),
            Block.box(0, 9.5, 0, 16, 15.5, 16));
    private static final VoxelShape SHAPE_ATTUNEMENT = Shapes.or(
            Block.box(0, 0, 0, 16, 2, 16),
            Block.box(4, 2, 4, 12, 10, 12),
            Block.box(0, 10, 0, 16, 16, 16));
    private static final VoxelShape SHAPE_CONSTELLATION = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(4, 4, 4, 12, 8, 12),
            Block.box(0, 8, 0, 16, 16, 16));

    public BlockAltar() {
        super(Properties.of()
                .mapColor(MapColor.QUARTZ)
                .strength(3.0F, 5.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops()
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(ALTAR_TYPE, AltarType.DISCOVERY));
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ALTAR_TYPE);
    }

    @Nonnull
    @Override

    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return switch (state.getValue(ALTAR_TYPE)) {
            case DISCOVERY -> SHAPE_DISCOVERY;
            case ATTUNEMENT -> SHAPE_ATTUNEMENT;
            default -> SHAPE_CONSTELLATION;
        };
    }

    @Nonnull
    @Override

    public InteractionResult use(@Nonnull BlockState state, @Nonnull Level level,
                                 @Nonnull BlockPos pos, @Nonnull Player player,
                                 @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof BlockEntityAltar altar) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            if (altar.getAltarType() == AltarType.DISCOVERY) {
                ResearchManager.informCraftedAltar(serverPlayer, AltarType.DISCOVERY);
            }
            NetworkHooks.openScreen(serverPlayer, altar, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(@Nonnull BlockState state, @Nonnull Level level,
                         @Nonnull BlockPos pos, @Nonnull BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BlockEntityAltar altar) {
            altar.dropContents();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityAltar(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                   @Nonnull BlockState state,
                                                                   @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.ALTAR.get());
    }

    /**
     * The 4 altar tier types. Ordered from lowest to highest progression.
     */
    public enum AltarType implements StringRepresentable {
        DISCOVERY(ProgressionTier.BASIC_CRAFT, 1),
        ATTUNEMENT(ProgressionTier.ATTUNEMENT, 2),
        CONSTELLATION(ProgressionTier.CONSTELLATION_CRAFT, 2),
        RADIANCE(ProgressionTier.TRAIT_CRAFT, 3);

        private final ProgressionTier requiredProgression;
        private final int minimumSources;

        AltarType(@Nonnull ProgressionTier requiredProgression, int minimumSources) {
            this.requiredProgression = requiredProgression;
            this.minimumSources = minimumSources;
        }

        /** The progression a player needs to craft recipes of this tier. */
        @Nonnull
        public ProgressionTier getRequiredProgression() {
            return requiredProgression;
        }

        /** How many kinds of starlight are needed to be able to fill the altar. */
        public int getMinimumSources() {
            return minimumSources;
        }

        public int getStarlightCapacity() {
            return 1000 << ordinal();
        }

        /** Whether this tier offers the given slot of the 5x5 grid. */
        public boolean hasSlot(int slot) {
            int x = slot % 5;
            int y = slot / 5;
            boolean isInner = x >= 1 && x <= 3 && y >= 1 && y <= 3;
            boolean isCorner = (x == 0 || x == 4) && (y == 0 || y == 4);
            boolean isEdgeCenter = (x == 2) != (y == 2) && !isInner;
            return switch (this) {
                case DISCOVERY -> isInner;
                case ATTUNEMENT -> isInner || isCorner;
                case CONSTELLATION -> !isEdgeCenter;
                case RADIANCE -> true;
            };
        }

        @Override
        @Nonnull
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /**
         * Get the tier level (0-based).
         */
        public int getOrdinalTier() {
            return ordinal();
        }

        /**
         * Whether this tier is at least the given tier.
         */
        public boolean isAtLeast(@Nonnull AltarType other) {
            return this.ordinal() >= other.ordinal();
        }
    }
}
