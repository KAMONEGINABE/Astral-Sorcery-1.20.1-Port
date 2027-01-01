package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.entity.EntityNocturnalSpark;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;

/** Makes a cloud of darkness that puts out lights and lets monsters spawn. */
public class ItemNocturnalPowder extends ItemUsableDust {

    @Nonnull
    @Override
    protected Projectile createSpark(@Nonnull Level level, @Nonnull Vec3 pos) {
        return new EntityNocturnalSpark(level, pos);
    }

    @Override
    protected boolean useOnBlock(@Nonnull UseOnContext ctx, @Nonnull Player player) {
        EntityNocturnalSpark spark = new EntityNocturnalSpark(ctx.getLevel(),
                Vec3.atCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace())));
        spark.setOwner(player);
        spark.setSpawning();
        return ctx.getLevel().addFreshEntity(spark);
    }
}
