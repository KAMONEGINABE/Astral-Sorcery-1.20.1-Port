package hellfirepvp.astralsorcery.common.auxiliary.link;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Linking tools select a {@link LinkableTileEntity} first and then any number of blocks to link it to.
 * Or they select a player first and then a block to link the player to. The selection lasts until the
 * player puts the tool away.
 */
public final class LinkHandler {

    private static final Map<UUID, LinkSession> sessions = new HashMap<>();

    private LinkHandler() {}

    /** Called when a block is clicked with a linking tool. */
    @Nonnull
    public static InteractionResult handleInteraction(@Nonnull Level level, @Nonnull Player player,
                                                      @Nonnull InteractionHand hand, @Nonnull ItemStack stack,
                                                      @Nonnull BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        BlockPos pos = hit.getBlockPos();
        LinkableTileEntity clicked = getTile(level, pos);
        LinkSession session = sessions.get(player.getUUID());
        if (session == null) {
            selectBlock(level, player, pos, clicked);
        } else if (session.entity() != null) {
            sessions.remove(player.getUUID());
            if (clicked != null && clicked.tryLinkEntity(player, session.entity())) {
                clicked.onEntityLinkCreate(player, session.entity());
            }
        } else {
            LinkableTileEntity source = getTile(level, session.pos());
            if (source == null) {
                sessions.remove(player.getUUID());
                selectBlock(level, player, pos, clicked);
            } else if (player.isShiftKeyDown()) {
                unlink(player, source, pos, clicked);
            } else {
                link(player, source, pos, clicked);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void selectBlock(@Nonnull Level level, @Nonnull Player player, @Nonnull BlockPos pos,
                                    @Nullable LinkableTileEntity clicked) {
        if (clicked != null && clicked.onSelect(player)) {
            sessions.put(player.getUUID(), new LinkSession(level.dimension(), pos.immutable(), null));
            send(player, ChatFormatting.GREEN, "astralsorcery.misc.link.start", clicked.getUnLocalizedDisplayName());
        }
    }

    private static void link(@Nonnull Player player, @Nonnull LinkableTileEntity source, @Nonnull BlockPos pos,
                             @Nullable LinkableTileEntity clicked) {
        if (clicked != null && !clicked.doesAcceptLinks() || !source.tryLinkBlock(player, pos)) return;
        source.onBlockLinkCreate(player, pos);
        send(player, ChatFormatting.GREEN, "astralsorcery.misc.link.link",
                source.getUnLocalizedDisplayName(), getName(clicked));
    }

    private static void unlink(@Nonnull Player player, @Nonnull LinkableTileEntity source, @Nonnull BlockPos pos,
                               @Nullable LinkableTileEntity clicked) {
        if (source.tryUnlink(player, pos)) {
            send(player, ChatFormatting.GREEN, "astralsorcery.misc.link.unlink",
                    source.getUnLocalizedDisplayName(), getName(clicked));
        }
    }

    /** Called when an entity is clicked with a linking tool. */
    @Nonnull
    public static InteractionResult handleEntityInteraction(@Nonnull Level level, @Nonnull Player player,
                                                            @Nonnull LivingEntity entity) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        LinkSession session = sessions.get(player.getUUID());
        if (session == null || session.entity() != null) {
            sessions.put(player.getUUID(), new LinkSession(level.dimension(), BlockPos.ZERO, entity));
            send(player, ChatFormatting.GREEN, "astralsorcery.misc.link.start", entity.getDisplayName());
        }
        return InteractionResult.SUCCESS;
    }

    /** Ends the selection of players who put the linking tool away or went to another dimension. */
    public static void tick(@Nonnull MinecraftServer server) {
        sessions.entrySet().removeIf(entry -> {
            Player player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) return true;
            LinkSession session = entry.getValue();
            LivingEntity entity = session.entity();
            if (holdsTool(player) && session.dimension() == player.level().dimension()
                    && (entity == null || entity.isAlive() && entity.level() == player.level())) {
                return false;
            }
            send(player, ChatFormatting.RED, "astralsorcery.misc.link.stop");
            return true;
        });
    }

    private static boolean holdsTool(@Nonnull Player player) {
        return player.getMainHandItem().getItem() instanceof IItemLinkingTool
                || player.getOffhandItem().getItem() instanceof IItemLinkingTool;
    }

    @Nullable
    private static LinkableTileEntity getTile(@Nonnull Level level, @Nonnull BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LinkableTileEntity tile ? tile : null;
    }

    @Nonnull
    private static Component getName(@Nullable LinkableTileEntity tile) {
        return tile != null ? tile.getUnLocalizedDisplayName()
                : Component.translatable("astralsorcery.misc.link.link.block");
    }

    private static void send(@Nonnull Player player, @Nonnull ChatFormatting color, @Nonnull String key,
                             @Nonnull Object... args) {
        MutableComponent message = Component.translatable(key, args);
        player.sendSystemMessage(message.withStyle(color));
    }

    public static void clearSession(@Nonnull UUID playerId) {
        sessions.remove(playerId);
    }

    /** Called on server stop. */
    public static void clearAll() {
        sessions.clear();
    }

    /** What a player selected, either the block at the position or the entity. */
    private record LinkSession(@Nonnull ResourceKey<Level> dimension, @Nonnull BlockPos pos,
                               @Nullable LivingEntity entity) {}
}
