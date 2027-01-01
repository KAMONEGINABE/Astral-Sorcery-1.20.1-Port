package hellfirepvp.astralsorcery.common.fluid;

import hellfirepvp.astralsorcery.client.effect.LiquidEffects;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.ForgeEventFactory;
import hellfirepvp.astralsorcery.common.crafting.nojson.LiquidStarlightCraftingRegistry;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.core.BlockPos;
import javax.annotation.Nonnull;

public class BlockLiquidStarlight extends LiquidBlock {

    private static final int HOT_TEMPERATURE = 600;
    private static final int AQUAMARINE_CHANCE = 800;

    public BlockLiquidStarlight() {
        super(() -> (FlowingFluid) FluidsAS.LIQUID_STARLIGHT.get(),
                Properties.of()
                        .noCollission()
                        .strength(100.0F)
                        .lightLevel(state -> 15)
                        .noLootTable()
                        .replaceable());
    }

    @Override
    public void onPlace(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                        @Nonnull BlockState oldState, boolean isMoving) {
        if (!reactWithNeighbors(level, pos)) {
            level.scheduleTick(pos, state.getFluidState().getType(), getFluid().getTickDelay(level));
        }
    }

    @Override
    public void neighborChanged(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                @Nonnull Block neighbor, @Nonnull BlockPos neighborPos, boolean isMoving) {
        if (!reactWithNeighbors(level, pos)) {
            level.scheduleTick(pos, state.getFluidState().getType(), getFluid().getTickDelay(level));
        }
    }

    /** Becomes sand next to hot liquids, and ice next to others. */
    private static boolean reactWithNeighbors(@Nonnull Level level, @Nonnull BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            FluidState fluid = level.getFluidState(neighbor);
            if (fluid.isEmpty() || fluid.getFluidType() == FluidsAS.LIQUID_STARLIGHT.get().getFluidType()) {
                continue;
            }
            boolean hot = fluid.getFluidType().getTemperature(fluid, level, neighbor) > HOT_TEMPERATURE;
            level.setBlockAndUpdate(pos, ForgeEventFactory.fireFluidPlaceBlockEvent(level, pos, pos,
                    hot ? getHotReaction(level) : getColdReaction()));
            return true;
        }
        return false;
    }

    @Nonnull
    private static BlockState getHotReaction(@Nonnull Level level) {
        if (!CommonConfig.CONFIG.liquidStarlightInteractionSand.get()) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (CommonConfig.CONFIG.liquidStarlightInteractionAquamarine.get()
                && level.getRandom().nextInt(AQUAMARINE_CHANCE) == 0) {
            return BlocksAS.AQUAMARINE_ORE.get().defaultBlockState();
        }
        return Blocks.SAND.defaultBlockState();
    }

    @Nonnull
    private static BlockState getColdReaction() {
        return CommonConfig.CONFIG.liquidStarlightInteractionIce.get()
                ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void animateTick(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                            @Nonnull RandomSource random) {
        LiquidEffects.playSurface(pos, 1F - (state.getValue(LEVEL) + 1F) / 8F, random);
    }

    @Override
    public void entityInside(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull Entity entity) {
        if (state.getValue(LEVEL) != 0) {
            return;
        }

        if (entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, true));
        } else if (entity instanceof ItemEntity itemEntity) {
            LiquidStarlightCraftingRegistry.tryCraft(itemEntity, pos);
            if (!level.isClientSide() && itemEntity.getItem().isEmpty()) {
                itemEntity.discard();
            }
        }
    }
}
