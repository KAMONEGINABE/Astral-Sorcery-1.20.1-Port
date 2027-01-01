/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.gateway.GatewayEffects;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.auxiliary.link.LinkableTileEntity;
import hellfirepvp.astralsorcery.common.data.world.GatewayHandler;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.PlayerReference;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * The celestial gateway. With a complete structure and a view of the sky it is part of the network of
 * gateways, and players standing on it see the others as stars. Its owner can lock it; then only
 * players who were granted access with a linking tool see it and travel to it.
 */
public class BlockEntityGateway extends BlockEntityTick implements Nameable, LinkableTileEntity {

    /** Where the constellations of players with access are shown, around the structure. */
    private static final List<BlockPos> ALLOWED_USER_OFFSETS = List.of(
            new BlockPos(-3, 0, -2), new BlockPos(-3, 0, -1), new BlockPos(-3, 0, 0), new BlockPos(-3, 0, 1),
            new BlockPos(-3, 0, 2), new BlockPos(-2, 0, 3), new BlockPos(-1, 0, 3), new BlockPos(0, 0, 3),
            new BlockPos(1, 0, 3), new BlockPos(2, 0, 3), new BlockPos(3, 0, 2), new BlockPos(3, 0, 1),
            new BlockPos(3, 0, 0), new BlockPos(3, 0, -1), new BlockPos(3, 0, -2), new BlockPos(2, 0, -3),
            new BlockPos(1, 0, -3), new BlockPos(0, 0, -3), new BlockPos(-1, 0, -3), new BlockPos(-2, 0, -3));

    private boolean registered = false;
    @Nullable
    private Component displayText = null;
    @Nullable
    private DyeColor color = null;
    private boolean locked = false;
    @Nullable
    private PlayerReference owner = null;
    private final Map<Integer, PlayerReference> allowedUsers = new HashMap<>();

    public BlockEntityGateway(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.GATEWAY.get(), pos, state);
    }

    @Nonnull
    public static BlockPos getAllowedUserOffset(int index) {
        return ALLOWED_USER_OFFSETS.get(Math.floorMod(index, ALLOWED_USER_OFFSETS.size()));
    }

    @Override
    public void tick() {
        super.tick();
        if (isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GatewayEffects.tick(this));
            return;
        }
        boolean complete = isComplete();
        if (complete && !registered) {
            registered = true;
            updateNetwork();
        } else if (!complete && (registered || getTicksExisted() == 1)) {
            registered = false;
            removeFromNetwork();
        }
    }

    /** Whether the structure is complete and the sky visible, so this can be used. */
    public boolean isComplete() {
        boolean sky = doesSeeSky();
        return hasMultiblock() && sky;
    }

    private void updateNetwork() {
        if (registered && getLevel() instanceof ServerLevel level) {
            GatewayHandler.get(level.getServer()).updateGateway(level.dimension(),
                    new GatewayNode(getBlockPos(), displayText, color, locked, owner, allowedUsers));
        }
    }

    public void removeFromNetwork() {
        if (getLevel() instanceof ServerLevel level) {
            GatewayHandler.get(level.getServer()).removeGateway(level.dimension(), getBlockPos());
        }
    }

    private void onChange() {
        updateNetwork();
        markForUpdate();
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

    // --- Access ---------------------------------------------------------------------------------

    public boolean isLocked() {
        return locked;
    }

    /** Lets only the owner and players who were granted access use this. */
    public void setLocked(boolean locked) {
        this.locked = locked;
        onChange();
    }

    @Nullable
    public PlayerReference getOwner() {
        return owner;
    }

    public void setOwner(@Nullable PlayerReference owner) {
        this.owner = owner;
        onChange();
    }

    public boolean isOwner(@Nonnull Player player) {
        return owner != null && owner.isPlayer(player);
    }

    @Nonnull
    public Map<Integer, PlayerReference> getAllowedUsers() {
        return Map.copyOf(allowedUsers);
    }

    public boolean canAddAllowedUser(@Nonnull PlayerReference player) {
        return owner != null && allowedUsers.size() < ALLOWED_USER_OFFSETS.size()
                && !allowedUsers.containsValue(player);
    }

    public boolean addAllowedUser(@Nonnull PlayerReference player) {
        Level level = getLevel();
        if (level == null || !canAddAllowedUser(player)) return false;
        List<Integer> free = IntStream.range(0, ALLOWED_USER_OFFSETS.size())
                .filter(index -> !allowedUsers.containsKey(index)).boxed().toList();
        allowedUsers.put(free.get(level.random.nextInt(free.size())), player);
        onChange();
        return true;
    }

    /** @return the player who lost access, null if they had none */
    @Nullable
    public PlayerReference removeAllowedUser(@Nonnull UUID player) {
        for (Map.Entry<Integer, PlayerReference> entry : allowedUsers.entrySet()) {
            if (entry.getValue().getPlayerUUID().equals(player)) {
                allowedUsers.remove(entry.getKey());
                onChange();
                return entry.getValue();
            }
        }
        return null;
    }

    // --- Name and color -------------------------------------------------------------------------

    public void setDisplayText(@Nullable Component displayText) {
        this.displayText = displayText;
        onChange();
    }

    @Nonnull
    @Override
    public Component getName() {
        return displayText != null ? displayText : getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public Component getCustomName() {
        return displayText;
    }

    @Nullable
    public DyeColor getColor() {
        return color;
    }

    public void setColor(@Nullable DyeColor color) {
        this.color = color;
        onChange();
    }

    // --- Linking tool ---------------------------------------------------------------------------

    @Nullable
    @Override
    public Level getLinkWorld() {
        return getLevel();
    }

    @Nonnull
    @Override
    public BlockPos getLinkPos() {
        return getBlockPos();
    }

    @Nonnull
    @Override
    public Component getUnLocalizedDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public boolean doesAcceptLinks() {
        return false;
    }

    @Override
    public boolean onSelect(@Nonnull Player player) {
        return false;
    }

    @Override
    public void onBlockLinkCreate(@Nonnull Player player, @Nonnull BlockPos other) {}

    @Override
    public boolean tryLinkBlock(@Nonnull Player player, @Nonnull BlockPos other) {
        return false;
    }

    @Override
    public boolean tryLinkEntity(@Nonnull Player player, @Nonnull Entity entity) {
        return entity instanceof Player other && canAddAllowedUser(PlayerReference.of(other));
    }

    @Override
    public void onEntityLinkCreate(@Nonnull Player player, @Nonnull Entity entity) {
        if (entity instanceof Player other && addAllowedUser(PlayerReference.of(other))) {
            Component message = Component.translatable("astralsorcery.misc.link.gateway.link",
                    other.getDisplayName()).withStyle(ChatFormatting.GREEN);
            player.sendSystemMessage(message);
            other.sendSystemMessage(message);
        }
    }

    @Override
    public boolean tryUnlink(@Nonnull Player player, @Nonnull BlockPos other) {
        return false;
    }

    @Nonnull
    @Override
    public List<BlockPos> getLinkedPositions() {
        return List.of();
    }

    // --- Saving ---------------------------------------------------------------------------------

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        GatewayNode node = GatewayNode.readDetails(getBlockPos(), compound);
        this.displayText = node.name();
        this.color = node.color();
        this.locked = node.locked();
        this.owner = node.owner();
        this.allowedUsers.clear();
        this.allowedUsers.putAll(node.allowedUsers());
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        GatewayNode.writeDetails(compound, displayText, color, locked, owner, allowedUsers);
    }
}
