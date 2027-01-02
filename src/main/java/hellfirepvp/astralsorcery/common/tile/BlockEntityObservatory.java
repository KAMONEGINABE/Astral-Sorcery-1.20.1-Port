package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.common.container.ContainerObservatory;
import hellfirepvp.astralsorcery.common.entity.EntityObservatoryHelper;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.MiscUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/** Has an invisible entity as its seat, and turns with the player who sits on it. */
public class BlockEntityObservatory extends BlockEntityTick implements MenuProvider {

    private static final float DEFAULT_PITCH = -45F;

    @Nullable
    private UUID helperId = null;
    private float yaw = 0;
    private float prevYaw = 0;
    private float pitch = DEFAULT_PITCH;
    private float prevPitch = DEFAULT_PITCH;

    public BlockEntityObservatory(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.OBSERVATORY.get(), pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel serverLevel && findHelper() == null) {
            createHelper(serverLevel);
        }
    }

    /** Whether the sky is open above it and around it. */
    public boolean isUsable() {
        Level level = getLevel();
        if (level == null) return false;
        for (BlockPos other : BlockPos.betweenClosed(worldPosition.offset(-1, 0, -1), worldPosition.offset(1, 0, 1))) {
            if (!other.equals(worldPosition) && level.isLoaded(other) && !MiscUtils.canSeeSky(level, other)) {
                return false;
            }
        }
        return MiscUtils.canSeeSky(level, worldPosition.above());
    }

    private void createHelper(@Nonnull ServerLevel level) {
        EntityObservatoryHelper helper = new EntityObservatoryHelper(EntityTypesAS.OBSERVATORY_HELPER.get(), level);
        helper.setObservatoryPos(worldPosition);
        helper.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.1, worldPosition.getZ() + 0.5, 0, 0);
        helperId = helper.getUUID();
        level.addFreshEntity(helper);
        markForUpdate();
    }

    /** The seat. Only known on the server. */
    @Nullable
    public EntityObservatoryHelper findHelper() {
        UUID id = helperId;
        return id != null && getLevel() instanceof ServerLevel serverLevel
                && serverLevel.getEntity(id) instanceof EntityObservatoryHelper helper && helper.isAlive() ? helper : null;
    }

    public boolean isHelper(@Nonnull EntityObservatoryHelper helper) {
        return helper.getUUID().equals(helperId);
    }

    public float getYaw(float partialTick) {
        return Mth.rotLerp(partialTick, prevYaw, yaw);
    }

    public float getPitch(float partialTick) {
        return Mth.lerp(partialTick, prevPitch, pitch);
    }

    /** @return whether something changed */
    public boolean setDirection(float pitch, float prevPitch, float yaw, float prevYaw) {
        boolean changed = this.pitch != pitch || this.prevPitch != prevPitch || this.yaw != yaw
                || this.prevYaw != prevYaw;
        this.pitch = pitch;
        this.prevPitch = prevPitch;
        this.yaw = yaw;
        this.prevYaw = prevYaw;
        return changed;
    }

    /** Once nobody turns it anymore. */
    public void stopTurning() {
        if (setDirection(pitch, pitch, yaw, yaw)) {
            markForUpdate();
        }
    }

    @Nonnull
    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.astralsorcery.observatory");
    }

    @Nonnull
    @Override
    public AbstractContainerMenu createMenu(int containerId, @Nonnull Inventory inventory, @Nonnull Player player) {
        return new ContainerObservatory(containerId, this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(4);
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        this.helperId = compound.hasUUID("entity") ? compound.getUUID("entity") : null;
        this.yaw = compound.getFloat("oYaw");
        this.prevYaw = compound.getFloat("oYawPrev");
        this.pitch = compound.contains("oPitch") ? compound.getFloat("oPitch") : DEFAULT_PITCH;
        this.prevPitch = compound.contains("oPitchPrev") ? compound.getFloat("oPitchPrev") : DEFAULT_PITCH;
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        UUID id = this.helperId;
        if (id != null) {
            compound.putUUID("entity", id);
        }
        compound.putFloat("oYaw", this.yaw);
        compound.putFloat("oYawPrev", this.prevYaw);
        compound.putFloat("oPitch", this.pitch);
        compound.putFloat("oPitchPrev", this.prevPitch);
    }
}
