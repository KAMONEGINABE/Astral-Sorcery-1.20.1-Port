package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.PowderEffects;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nonnull;

/** Thrown illumination powder. Places a floating light at the block it hits. */
public class EntityIlluminationSpark extends ThrowableProjectile {

    public EntityIlluminationSpark(@Nonnull EntityType<? extends EntityIlluminationSpark> type, @Nonnull Level level) {
        super(type, level);
    }

    public EntityIlluminationSpark(@Nonnull Level level, @Nonnull Vec3 pos) {
        super(EntityTypesAS.ILLUMINATION_SPARK.get(), pos.x, pos.y, pos.z, level);
    }

    /** @return true if a light was placed at the position or, if that is taken, next to it */
    public static boolean placeLight(@Nonnull Level level, @Nonnull BlockPos clicked, @Nonnull Direction face,
                                     @Nonnull Player player, @Nonnull ItemStack stack) {
        BlockPos pos = BlockUtils.isReplaceable(level, clicked) ? clicked : clicked.relative(face);
        return BlockUtils.isReplaceable(level, pos)
                && player.mayUseItemAt(pos, face, stack)
                && !ForgeEventFactory.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, pos), face)
                && level.setBlockAndUpdate(pos, BlocksAS.FLARE_LIGHT.get().defaultBlockState());
    }

    @Override
    protected void defineSynchedData() {
        // Nothing to sync
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            PowderEffects.playIlluminationSpark(this);
        }
    }

    @Override
    protected void onHit(@Nonnull HitResult result) {
        if (level().isClientSide()) {
            return;
        }
        if (result instanceof BlockHitResult hit && getOwner() instanceof Player player) {
            placeLight(level(), hit.getBlockPos(), hit.getDirection(), player, ItemStack.EMPTY);
        }
        discard();
    }
}
