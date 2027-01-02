package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.item.block.ItemBlockCollectorCrystal;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Collector Crystal — a starlight source that collects from the sky.
 *
 * <p>1.16 -> 1.20 changes:
 * Material removed, IBlockReader -> BlockGetter,
 * ISelectionContext -> CollisionContext,
 * Block light emission via properties.lightLevel(state -> val)</p>
 */
public class BlockCollectorCrystal extends BlockEntityBlock {

    private static final VoxelShape SHAPE = Block.box(4.5, 0, 4.5, 11.5, 16, 11.5);

    private final boolean celestial;

    public BlockCollectorCrystal(boolean celestial) {
        super(Properties.of()
                .mapColor(celestial ? MapColor.COLOR_CYAN : MapColor.QUARTZ)
                .strength(-1.0F, 3_600_000.0F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .lightLevel(state -> 11));
        this.celestial = celestial;
    }

    /**
     * Whether this is a celestial collector crystal (higher tier).
     */
    public boolean isCelestial() {
        return celestial;
    }

    @Nonnull
    @Override

    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return SHAPE;
    }

    /** Only crystals placed by a player can be broken. */
    @Override
    public float getDestroyProgress(@Nonnull BlockState state, @Nonnull Player player,
                                    @Nonnull BlockGetter level, @Nonnull BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityCollectorCrystal crystal && crystal.isPlayerMade()) {
            int divisor = ForgeHooks.isCorrectToolForDrops(state, player) ? 30 : 100;
            return player.getDigSpeed(state, pos) / 4.0F / divisor;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                            @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof BlockEntityCollectorCrystal collector)) return;
        Item item = stack.getItem();
        if (item instanceof ConstellationItem cItem) {
            collector.setAttunedConstellation(cItem.getAttunedConstellation(stack));
            collector.setTraitConstellation(cItem.getTraitConstellation(stack));
        }
        collector.updateData(placer instanceof Player ? placer.getUUID() : null, celestial);
    }

    @Nonnull
    @Override
    public ItemStack getCloneItemStack(@Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                       @Nonnull BlockState state) {
        ItemStack stack = new ItemStack(this);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof BlockEntityCollectorCrystal collector) {
            ItemBlockCollectorCrystal ibcc = (ItemBlockCollectorCrystal) stack.getItem();
            ibcc.setAttributes(stack, collector.getAttributes());
            ibcc.setAttunedConstellation(stack, collector.getAttunedConstellation());
            ibcc.setTraitConstellation(stack, collector.getTraitConstellation());
        }
        return stack;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityCollectorCrystal(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                   @Nonnull BlockState state,
                                                                   @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.COLLECTOR_CRYSTAL.get());
    }
}
