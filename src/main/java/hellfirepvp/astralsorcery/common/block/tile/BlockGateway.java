/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.item.gem.ItemAquamarine;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import hellfirepvp.astralsorcery.common.util.PlayerReference;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * The celestial gateway, a thin platform to stand on. Its owner locks it with an aquamarine; then
 * nobody else can break it.
 */
public class BlockGateway extends BlockEntityBlock {

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 1, 15);
    private static final String TAG_COLOR = "color";

    public BlockGateway() {
        super(Properties.of()
                .strength(-1F, 3_600_000F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .lightLevel(state -> 12));
    }

    /** The color an item was dyed in, null if it wasn't. */
    @Nullable
    public static DyeColor getColor(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_COLOR) ? NBTHelper.readEnum(tag, TAG_COLOR, DyeColor.class) : null;
    }

    public static void setColor(@Nonnull ItemStack stack, @Nullable DyeColor color) {
        if (color == null) {
            stack.removeTagKey(TAG_COLOR);
        } else {
            NBTHelper.writeEnum(stack.getOrCreateTag(), TAG_COLOR, color);
        }
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable BlockGetter level,
                                @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DyeColor color = getColor(stack);
        if (color != null) {
            tooltip.add(ColorUtils.getTranslation(color).withStyle(ColorUtils.textFormattingForDye(color)));
        }
    }

    @Nonnull
    @Override
    public ItemStack getCloneItemStack(@Nonnull BlockState state, @Nonnull HitResult target,
                                       @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull Player player) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof BlockEntityGateway gateway) {
            if (gateway.hasCustomName()) {
                stack.setHoverName(gateway.getName());
            }
            setColor(stack, gateway.getColor());
        }
        return stack;
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityGateway(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                  @Nonnull BlockState state,
                                                                  @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.GATEWAY.get());
    }

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                            @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BlockEntityGateway gateway) {
            if (stack.hasCustomHoverName()) {
                gateway.setDisplayText(stack.getHoverName());
            }
            gateway.setColor(getColor(stack));
            if (placer instanceof Player player) {
                gateway.setOwner(PlayerReference.of(player));
            }
        }
    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                 @Nonnull Player player, @Nonnull InteractionHand hand,
                                 @Nonnull BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BlockEntityGateway gateway) || !gateway.isOwner(player)) {
            return InteractionResult.PASS;
        }
        if (gateway.isLocked()) {
            if (!level.isClientSide()) {
                player.getInventory().placeItemBackInInventory(new ItemStack(ItemsAS.AQUAMARINE.get()));
                gateway.setLocked(false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ItemAquamarine) {
            if (!level.isClientSide()) {
                held.shrink(1);
                gateway.setLocked(true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    @Override
    public float getDestroyProgress(@Nonnull BlockState state, @Nonnull Player player,
                                    @Nonnull BlockGetter level, @Nonnull BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityGateway gateway
                && (!gateway.isLocked() || gateway.isOwner(player))) {
            int divisor = ForgeHooks.isCorrectToolForDrops(state, player) ? 30 : 100;
            return player.getDigSpeed(state, pos) / 2.5F / divisor;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public void onRemove(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                         @Nonnull BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof BlockEntityGateway gateway) {
            gateway.removeFromNetwork();
            if (gateway.isLocked()) {
                popResource(level, pos, new ItemStack(ItemsAS.AQUAMARINE.get()));
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nonnull
    @Override
    public BlockState updateShape(@Nonnull BlockState state, @Nonnull Direction facing,
                                  @Nonnull BlockState facingState, @Nonnull LevelAccessor level,
                                  @Nonnull BlockPos pos, @Nonnull BlockPos facingPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean canSurvive(@Nonnull BlockState state, @Nonnull LevelReader level, @Nonnull BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BlockEntityGateway gateway && gateway.isLocked()
                || canSupportRigidBlock(level, pos.below());
    }

    @Override
    public boolean isPathfindable(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                  @Nonnull PathComputationType type) {
        return false;
    }
}
