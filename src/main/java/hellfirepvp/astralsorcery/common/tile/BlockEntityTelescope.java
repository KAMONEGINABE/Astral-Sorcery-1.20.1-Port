package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntitySynchronized;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;

/** Knows the direction the telescope is turned to. */
public class BlockEntityTelescope extends BlockEntitySynchronized {

    private TelescopeRotation rotation = TelescopeRotation.N;

    public BlockEntityTelescope(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.TELESCOPE.get(), pos, state);
    }

    @Nonnull
    public TelescopeRotation getRotation() {
        return rotation;
    }

    public void setRotation(@Nonnull TelescopeRotation rotation) {
        this.rotation = rotation;
        markForUpdate();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1).expandTowards(0, 1, 0);
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        int last = TelescopeRotation.values().length - 1;
        this.rotation = TelescopeRotation.values()[Mth.clamp(compound.getInt("rotation"), 0, last)];
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.putInt("rotation", this.rotation.ordinal());
    }

    /** Clockwise, beginning in the north. */
    public enum TelescopeRotation {
        N,
        N_E,
        E,
        S_E,
        S,
        S_W,
        W,
        N_W;

        @Nonnull
        public TelescopeRotation nextClockwise() {
            return values()[(ordinal() + 1) % values().length];
        }

        @Nonnull
        public TelescopeRotation nextCounterClockwise() {
            return values()[(ordinal() + values().length - 1) % values().length];
        }
    }
}
