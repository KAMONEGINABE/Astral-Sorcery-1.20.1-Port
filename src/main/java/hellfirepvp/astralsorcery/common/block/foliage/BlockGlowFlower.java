package hellfirepvp.astralsorcery.common.block.foliage;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.PlantType;

import javax.annotation.Nonnull;

/**
 * A faintly glowing flower. It needs no soil and grows on any floor, also in caves. Shears pick it, anything
 * else turns it into glowstone dust. A suspicious stew made of it gives luck.
 */
public class BlockGlowFlower extends FlowerBlock {

    private static final VoxelShape SHAPE = Block.box(1.5, 0, 1.5, 14.5, 13, 14.5);
    private static final int STEW_DURATION_SECONDS = 2;

    public BlockGlowFlower() {
        super(() -> MobEffects.LUCK, STEW_DURATION_SECONDS, Properties.of()
                .mapColor(MapColor.PLANT)
                .strength(0.0F)
                .sound(SoundType.GRASS)
                .noCollission()
                .offsetType(OffsetType.XZ)
                .pushReaction(PushReaction.DESTROY)
                .lightLevel(state -> 5));
    }

    @Override
    @Nonnull
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        Vec3 offset = state.getOffset(level, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    public int getExpDrop(BlockState state, LevelReader level, RandomSource random, BlockPos pos,
                          int fortuneLevel, int silkTouchLevel) {
        if (silkTouchLevel == 0) {
            return 0;
        }
        if (fortuneLevel > 0) {
            return fortuneLevel * Mth.nextInt(random, 2, 5);
        }
        return Mth.nextInt(random, 1, 2);
    }

    @Override
    public PlantType getPlantType(BlockGetter level, BlockPos pos) {
        return PlantType.CAVE;
    }
}
