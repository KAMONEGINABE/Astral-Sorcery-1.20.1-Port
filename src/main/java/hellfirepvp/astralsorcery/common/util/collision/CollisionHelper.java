package hellfirepvp.astralsorcery.common.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/** Adds the boxes of the {@link CollisionManager} to what an entity collides with. */
public final class CollisionHelper {

    private CollisionHelper() {}

    @Nonnull
    public static List<VoxelShape> withAdditionalShapes(@Nonnull List<VoxelShape> shapes, @Nonnull Entity entity) {
        if (!CollisionManager.needsCustomCollision(entity)) return shapes;
        List<VoxelShape> all = new ArrayList<>(shapes);
        for (AABB box : CollisionManager.getAdditionalBoundingBoxes(entity)) {
            all.add(Shapes.create(box));
        }
        return all;
    }
}
