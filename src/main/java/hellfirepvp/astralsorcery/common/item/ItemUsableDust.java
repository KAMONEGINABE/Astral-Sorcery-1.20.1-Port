package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;

/** A dust that players and dispensers throw, or that is used on a block directly. */
public abstract class ItemUsableDust extends ItemAS implements DispenseItemBehavior {

    private static final float THROW_SPEED = 0.7F;
    private static final float THROW_INACCURACY = 0.9F;

    /** @return the spark that is thrown, without any motion */
    @Nonnull
    protected abstract Projectile createSpark(@Nonnull Level level, @Nonnull Vec3 pos);

    /** @return true if the dust was used up */
    protected abstract boolean useOnBlock(@Nonnull UseOnContext ctx, @Nonnull Player player);

    @Nonnull
    @Override
    public InteractionResult useOn(@Nonnull UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!ctx.getLevel().isClientSide() && useOnBlock(ctx, player) && !player.isCreative()) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            Projectile spark = createSpark(level, player.getEyePosition().subtract(0, 0.1, 0));
            spark.setOwner(player);
            spark.shootFromRotation(player, player.getXRot(), player.getYRot(), 0F, THROW_SPEED, THROW_INACCURACY);
            if (level.addFreshEntity(spark) && !player.isCreative()) {
                held.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Nonnull
    @Override
    public ItemStack dispense(@Nonnull BlockSource source, @Nonnull ItemStack stack) {
        Direction face = source.getBlockState().getValue(DispenserBlock.FACING);
        Position muzzle = DispenserBlock.getDispensePosition(source);
        Projectile spark = createSpark(source.getLevel(), new Vec3(muzzle.x(), muzzle.y(), muzzle.z()));
        spark.shoot(face.getStepX(), face.getStepY() + 0.1F, face.getStepZ(), THROW_SPEED, THROW_INACCURACY);
        if (source.getLevel().addFreshEntity(spark)) {
            stack.shrink(1);
        }
        return stack;
    }
}
