package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.CrystalEffects;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster.GrowthStageType;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/**
 * Ticks gem crystal cluster growth. The cluster grows through 3 stages within its
 * variant type (DAY/NIGHT/SKY) and slowly degrades at the final stage.
 *
 * <p>1.16 → 1.20: 3 stages (0-2) become 9 enum variants grouped by type;
 * growth advances within the variant bucket (type * 3 + level).</p>
 */
public class BlockEntityGemCrystals extends BlockEntityTick {

    public static final int TICK_GROWTH_CHANCE = 10_000;

    public BlockEntityGemCrystals(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.GEM_CRYSTAL_CLUSTER.get(), pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        if (level == null) return;
        GrowthStageType stage = getGrowth();
        if (level.isClientSide()) {
            if (stage.getGrowthStage() == 2) {
                CrystalEffects.playGrownGem(getBlockState(), getBlockPos(), stage.getDisplayColor());
            }
        } else if (stage.getGrowthStage() < 2) {
            if (doesSeeSky()) {
                tryGrowWithChance(level, TICK_GROWTH_CHANCE);
            }
        } else if (level.getRandom().nextInt(4000) == 0) {
            setGrowth(stage.shrink());
        }
    }

    private void tryGrowWithChance(@Nonnull Level level, int growthChance) {
        float night = DayTimeHelper.getCurrentDaytimeDistribution(level);
        int chance = (int) (growthChance * (1F - (0.2F * night)));
        if (level.getRandom().nextInt(Math.max(chance, 1)) == 0) {
            setGrowth(getGrowth().grow(level));
        }
    }

    @Nonnull
    public GrowthStageType getGrowth() {
        return getBlockState().getValue(BlockGemCrystalCluster.STAGE);
    }

    public void setGrowth(@Nonnull GrowthStageType stage) {
        Level level = getLevel();
        if (level != null) {
            level.setBlock(getBlockPos(), getBlockState().setValue(BlockGemCrystalCluster.STAGE, stage),
                    Block.UPDATE_ALL);
        }
    }
}
