package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGemCrystals;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Locale;

/**
 * Gem crystal cluster — grows in three stages (DAY/NIGHT/SKY) influenced by perk gem type.
 * Spawns during world gen.
 */
public class BlockGemCrystalCluster extends BlockCrystalCluster {

    public static final EnumProperty<GrowthStageType> STAGE = EnumProperty.create("stage", GrowthStageType.class);

    private static final VoxelShape SHAPE_0 = Block.box(4, 0, 4, 12, 6, 12);
    private static final VoxelShape SHAPE_1 = Block.box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape SHAPE_2_SKY = Block.box(5, 0, 5, 11, 10, 11);
    private static final VoxelShape SHAPE_2_DAY = Block.box(4, 0, 4, 12, 10, 12);
    private static final VoxelShape SHAPE_2_NIGHT = Block.box(5, 0, 5, 11, 8, 11);

    public BlockGemCrystalCluster() {
        super(MapColor.TERRACOTTA_WHITE, 6);
        registerDefaultState(stateDefinition.any().setValue(STAGE, GrowthStageType.STAGE_0));
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Nonnull
    @Override
    protected VoxelShape getShape(@Nonnull BlockState state) {
        return switch (state.getValue(STAGE)) {
            case STAGE_0 -> SHAPE_0;
            case STAGE_1 -> SHAPE_1;
            case STAGE_2_SKY -> SHAPE_2_SKY;
            case STAGE_2_DAY -> SHAPE_2_DAY;
            case STAGE_2_NIGHT -> SHAPE_2_NIGHT;
        };
    }

    @Nonnull
    @Override
    protected PktPlayEffect createBreakEffect(@Nonnull BlockState state, @Nonnull BlockPos pos) {
        return new PktPlayEffect(PktPlayEffect.EffectType.GEM_CRYSTAL_BREAK, pos, state.getValue(STAGE).ordinal());
    }

    @Nonnull
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityGemCrystals(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                   @Nonnull BlockState state,
                                                                   @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.GEM_CRYSTAL_CLUSTER.get());
    }

    /** The time of day at which a cluster is done growing decides what becomes of it. */
    public enum GrowthStageType implements StringRepresentable {
        STAGE_0(0, Color.WHITE),
        STAGE_1(1, Color.WHITE),
        STAGE_2_SKY(2, ColorsAS.GEM_SKY),
        STAGE_2_DAY(2, ColorsAS.GEM_DAY),
        STAGE_2_NIGHT(2, ColorsAS.GEM_NIGHT);

        private final int growthStage;
        private final Color displayColor;

        GrowthStageType(int growthStage, @Nonnull Color displayColor) {
            this.growthStage = growthStage;
            this.displayColor = displayColor;
        }

        public int getGrowthStage() {
            return growthStage;
        }

        @Nonnull
        public Color getDisplayColor() {
            return displayColor;
        }

        @Nonnull
        public GrowthStageType grow(@Nonnull Level level) {
            return switch (this) {
                case STAGE_0 -> STAGE_1;
                case STAGE_1 -> DayTimeHelper.isDay(level) ? STAGE_2_DAY
                        : DayTimeHelper.isNight(level) ? STAGE_2_NIGHT : STAGE_2_SKY;
                default -> this;
            };
        }

        @Nonnull
        public GrowthStageType shrink() {
            return growthStage == 2 ? STAGE_1 : STAGE_0;
        }

        @Nonnull
        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
