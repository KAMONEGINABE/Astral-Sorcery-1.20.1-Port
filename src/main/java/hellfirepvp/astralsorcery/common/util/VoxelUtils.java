package hellfirepvp.astralsorcery.common.util;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Utility for combining multiple VoxelShapes.
 *
 * <p>1.16 → 1.20 renames:
 * IBooleanFunction → BooleanOp,
 * VoxelShapes → Shapes.</p>
 */
public class VoxelUtils {

    @Nonnull
    public static VoxelShape combineAll(@Nonnull BooleanOp fct, @Nonnull VoxelShape... shapes) {
        return combineAll(fct, Arrays.asList(shapes));
    }

    @Nonnull
    public static VoxelShape combineAll(@Nonnull BooleanOp fct, @Nonnull List<VoxelShape> shapes) {
        if (shapes.isEmpty()) {
            return Shapes.empty();
        }
        VoxelShape first = shapes.get(0);
        for (int i = 1; i < shapes.size(); i++) {
            first = Shapes.join(first, shapes.get(i), fct);
        }
        return first;
    }

    /**
     * Box of a block that stands on the side it is mounted to, for all six directions.
     *
     * @param margin distance to the block's sides, in pixels
     * @param height height above the side it is mounted to, in pixels
     * @return the boxes by the direction the block faces, away from its mounting side
     */
    @Nonnull
    public static Map<Direction, VoxelShape> mountedBoxes(double margin, double height) {
        double min = margin;
        double max = 16 - margin;
        double end = 16 - height;
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        shapes.put(Direction.UP, Block.box(min, 0, min, max, height, max));
        shapes.put(Direction.DOWN, Block.box(min, end, min, max, 16, max));
        shapes.put(Direction.SOUTH, Block.box(min, min, 0, max, max, height));
        shapes.put(Direction.NORTH, Block.box(min, min, end, max, max, 16));
        shapes.put(Direction.EAST, Block.box(0, min, min, height, max, max));
        shapes.put(Direction.WEST, Block.box(end, min, min, 16, max, max));
        return shapes;
    }
}
