package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.entity.EntityIlluminationSpark;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;

/** Places a floating light, or is thrown to place it further away. */
public class ItemIlluminationPowder extends ItemUsableDust {

    @Nonnull
    @Override
    protected Projectile createSpark(@Nonnull Level level, @Nonnull Vec3 pos) {
        return new EntityIlluminationSpark(level, pos);
    }

    @Override
    protected boolean useOnBlock(@Nonnull UseOnContext ctx, @Nonnull Player player) {
        return EntityIlluminationSpark.placeLight(ctx.getLevel(), ctx.getClickedPos(), ctx.getClickedFace(),
                player, ctx.getItemInHand());
    }
}
