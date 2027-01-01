package hellfirepvp.astralsorcery.mixin;

import hellfirepvp.astralsorcery.common.util.collision.CollisionHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import javax.annotation.Nullable;
import java.util.List;

/** Has entities collide with the boxes of {@link CollisionHelper} as well, e.g. to walk on air. */
@Mixin(Entity.class)
public class MixinEntity {

    @ModifyVariable(method = "collideBoundingBox", at = @At("HEAD"), argsOnly = true)
    private static List<VoxelShape> astralsorcery$addCustomCollision(List<VoxelShape> potentialHits,
                                                                     @Nullable Entity entity) {
        return entity == null ? potentialHits : CollisionHelper.withAdditionalShapes(potentialHits, entity);
    }
}
