package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.common.container.ContainerObservatory;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** The seat of an observatory. Turns the observatory with the player who sits on it. */
public class EntityObservatoryHelper extends Entity {

    private static final EntityDataAccessor<BlockPos> OBSERVATORY =
            SynchedEntityData.defineId(EntityObservatoryHelper.class, EntityDataSerializers.BLOCK_POS);
    /** Where the seat is, as seen from the middle of the observatory. */
    private static final double SEAT_BACK = -0.85;
    private static final double SEAT_SIDE = 0.15;
    private static final double SEAT_HEIGHT = 0.4;

    public EntityObservatoryHelper(@Nonnull EntityType<?> type, @Nonnull Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OBSERVATORY, BlockPos.ZERO);
    }

    public void setObservatoryPos(@Nonnull BlockPos pos) {
        this.entityData.set(OBSERVATORY, pos);
    }

    /** The observatory this is the seat of. */
    @Nullable
    public BlockEntityObservatory getObservatory() {
        BlockPos pos = this.entityData.get(OBSERVATORY);
        return level().isLoaded(pos) && level().getBlockEntity(pos) instanceof BlockEntityObservatory observatory
                && observatory.isHelper(this) ? observatory : null;
    }

    @Override
    public void tick() {
        super.tick();
        BlockEntityObservatory observatory = getObservatory();
        if (observatory == null) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (getFirstPassenger() instanceof Player player) {
            turnObservatory(observatory, player);
            if (!level().isClientSide()) {
                observatory.markForUpdate();
            }
        } else {
            this.yRotO = getYRot();
            this.xRotO = getXRot();
            if (!level().isClientSide()) {
                observatory.stopTurning();
            }
        }
        if (!level().isClientSide() && !observatory.isUsable()) {
            ejectPassengers();
        }
    }

    /** The telescope follows the view of a player looking through it. Otherwise, only the seat turns with them. */
    public void turnObservatory(@Nonnull BlockEntityObservatory observatory, @Nonnull Player player) {
        if (player.containerMenu instanceof ContainerObservatory) {
            setYRot(player.yHeadRot);
            this.yRotO = player.yHeadRotO;
            setXRot(player.getXRot());
            this.xRotO = player.xRotO;
        } else {
            setYRot(player.yBodyRot);
            this.yRotO = player.yBodyRotO;
            this.xRotO = getXRot();
        }
        observatory.setDirection(getXRot(), this.xRotO, getYRot(), this.yRotO);

        double yaw = -Math.toRadians(getYRot());
        BlockPos pos = observatory.getBlockPos();
        setPos(pos.getX() + 0.5 + Math.sin(yaw) * SEAT_BACK - Math.cos(yaw) * SEAT_SIDE,
                pos.getY() + SEAT_HEIGHT,
                pos.getZ() + 0.5 + Math.cos(yaw) * SEAT_BACK + Math.sin(yaw) * SEAT_SIDE);
        this.xo = this.xOld = getX();
        this.yo = this.yOld = getY();
        this.zo = this.zOld = getZ();
    }

    @Override
    protected boolean canAddPassenger(@Nonnull Entity passenger) {
        BlockEntityObservatory observatory = getObservatory();
        return super.canAddPassenger(passenger) && observatory != null && observatory.isUsable();
    }

    @Override
    public boolean isSilent() {
        return true;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Nonnull
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    /** Else, a player's client would decide where it is. */
    @Override
    public boolean isControlledByLocalInstance() {
        return false;
    }

    @Override
    public ItemStack getPickedResult(HitResult target) {
        return new ItemStack(BlocksAS.OBSERVATORY.get());
    }

    @Override
    protected void readAdditionalSaveData(@Nonnull CompoundTag compound) {
        if (compound.contains("observatory")) {
            setObservatoryPos(BlockPos.of(compound.getLong("observatory")));
        }
    }

    @Override
    protected void addAdditionalSaveData(@Nonnull CompoundTag compound) {
        compound.putLong("observatory", this.entityData.get(OBSERVATORY).asLong());
    }

    @Nonnull
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
