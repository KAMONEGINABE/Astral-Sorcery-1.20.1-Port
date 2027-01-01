package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.world.GatewayHandler;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.starlight.IStarlightReceiver;
import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Block entity for the Celestial Gateway.
 * A teleportation node in the gateway network for cross-dimension travel.
 * Stores display name and multiblock validity; registers/unregisters
 * with {@link GatewayHandler} on placement and removal.
 *
 * <p>On first tick, registers with the GatewayHandler to join the
 * teleportation network. On removal, unregisters so the network
 * stays consistent. The gateway ID is persistent via NBT.</p>
 *
 * <p>1.16 -> 1.20 changes:
 * TileEntity -> BlockEntity, tick via BlockEntityTicker,
 * GatewayHelper -> GatewayHandler (SavedData)</p>
 */
public class BlockEntityGateway extends BlockEntityTick implements IStarlightReceiver {

    /** How often to re-validate the multiblock structure (ticks). */
    private static final int STRUCTURE_CHECK_INTERVAL = 60;

    private static final double MAX_STARLIGHT_BUFFER = 1000.0;
    private static final double MAX_STARLIGHT_INPUT = 10.0;

    @Nonnull
    private UUID gatewayId = UUID.randomUUID();

    @Nullable
    private String displayName = null;

    @Nonnull
    private DyeColor color = DyeColor.WHITE;

    private boolean registeredInNetwork = false;
    private double starlightBuffer = 0.0;

    public BlockEntityGateway(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.GATEWAY.get(), pos, state);
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        if (!isClientSide()) {
            registerInNetwork();
            StarlightNetworkHelper.registerReceiver(getLevel(), getBlockPos(), this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isClientSide()) {
            // Client-side: portal vortex particles handled by renderer
            return;
        }

        doesSeeSky();
        hasMultiblock();
    }

    /**
     * Registers this gateway in the server-wide network.
     * Called on first tick and when loaded from NBT.
     */
    private void registerInNetwork() {
        Level level = getLevel();
        if (level == null || level.isClientSide()) return;
        if (registeredInNetwork) return;

        ServerLevel serverLevel = (ServerLevel) level;
        GatewayHandler handler = GatewayHandler.get(serverLevel.getServer());
        handler.registerGateway(gatewayId, serverLevel.dimension(), worldPosition, displayName);
        registeredInNetwork = true;
        AstralSorcery.log.debug("Gateway BE registered: {} at {}", gatewayId, worldPosition);
    }

    /**
     * Unregisters this gateway from the network.
     * Called when the block is broken or the BE is removed.
     */
    private void unregisterFromNetwork() {
        Level level = getLevel();
        if (level == null || level.isClientSide()) return;
        if (!registeredInNetwork) return;

        ServerLevel serverLevel = (ServerLevel) level;
        GatewayHandler handler = GatewayHandler.get(serverLevel.getServer());
        handler.unregisterGateway(gatewayId);
        registeredInNetwork = false;
        AstralSorcery.log.debug("Gateway BE unregistered: {} at {}", gatewayId, worldPosition);
    }

    @Override
    public void setRemoved() {
        unregisterFromNetwork();
        if (!isChunkUnloaded()) {
            StarlightNetworkHelper.removeNode(getLevel(), getBlockPos());
        }
        super.setRemoved();
    }

    @Nonnull
    @Override
    public PatternBlockArray getRequiredStructure() {
        return StructuresAS.getGateway();
    }

    @Override
    protected boolean seesSkyInNoSkyWorlds() {
        return true;
    }

    // ---- IStarlightReceiver ----

    @Override
    public void receiveStarlight(double amount, @Nullable ResourceLocation constellation) {
        this.starlightBuffer = Math.min(MAX_STARLIGHT_BUFFER, this.starlightBuffer + amount);
    }

    @Override
    public double getMaxStarlightInput() {
        return MAX_STARLIGHT_INPUT;
    }

    @Override
    @Nullable
    public Level getReceiverLevel() {
        return getLevel();
    }

    /**
     * Attempts to consume the given amount of starlight from the buffer.
     *
     * @return true if the buffer had enough starlight and it was deducted; false otherwise
     */
    public boolean consumeStarlight(double amount) {
        if (this.starlightBuffer >= amount) {
            this.starlightBuffer -= amount;
            markForUpdate();
            return true;
        }
        return false;
    }

    public double getStarlightBuffer() {
        return starlightBuffer;
    }

    // ---- Public API ----

    @Nonnull
    public UUID getGatewayId() {
        return gatewayId;
    }

    @Nullable
    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(@Nullable String name) {
        this.displayName = name;
        // Update display name in the network as well
        if (!isClientSide() && registeredInNetwork) {
            Level level = getLevel();
            if (level instanceof ServerLevel serverLevel) {
                GatewayHandler handler = GatewayHandler.get(serverLevel.getServer());
                handler.unregisterGateway(gatewayId);
                handler.registerGateway(gatewayId, serverLevel.dimension(), worldPosition, name);
            }
        }
        markForUpdate();
    }

    public boolean isStructureValid() {
        return hasMultiblock() && doesSeeSky();
    }

    @Nonnull
    public DyeColor getColor() {
        return color;
    }

    public void setColor(@Nonnull DyeColor color) {
        this.color = color;
        markForUpdate();
    }

    /**
     * Stores the given DyeColor in the item's NBT so the placed gateway can read it.
     * Called by the change_gateway_color crafting recipe.
     */
    public static void setItemColor(@Nonnull ItemStack stack, @Nonnull DyeColor color) {
        stack.getOrCreateTag().putInt("gatewayColor", color.getId());
    }

    @Nullable
    public static DyeColor getItemColor(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("gatewayColor")) return null;
        return DyeColor.byId(tag.getInt("gatewayColor"));
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        if (compound.contains("gatewayId")) {
            this.gatewayId = compound.getUUID("gatewayId");
        }
        if (compound.contains("displayName")) {
            this.displayName = compound.getString("displayName");
        } else {
            this.displayName = null;
        }
        if (compound.contains("gatewayColor")) {
            this.color = DyeColor.byId(compound.getInt("gatewayColor"));
        }
        this.starlightBuffer = compound.getDouble("starlightBuffer");
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.putUUID("gatewayId", gatewayId);
        String dn = displayName;
        if (dn != null) {
            compound.putString("displayName", dn);
        }
        compound.putInt("gatewayColor", color.getId());
        compound.putDouble("starlightBuffer", starlightBuffer);
    }

}
