package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Switches an option on or off that is stored with the player's progress.
 */
public class PktToggleClientOption {

    private final Option option;

    public PktToggleClientOption(@Nonnull Option option) {
        this.option = option;
    }

    public static void encode(@Nonnull PktToggleClientOption pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeEnum(pkt.option);
    }

    @Nonnull
    public static PktToggleClientOption decode(@Nonnull FriendlyByteBuf buf) {
        return new PktToggleClientOption(buf.readEnum(Option.class));
    }

    @Nonnull
    public Option getOption() {
        return option;
    }

    public static void handle(@Nonnull PktToggleClientOption pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || pkt.option != Option.DISABLE_PERK_ABILITIES
                    || !ResearchManager.togglePerkAbilities(player)) {
                return;
            }
            boolean enabled = ResearchHelper.getProgress(player, LogicalSide.SERVER).doPerkAbilities();
            MutableComponent status = enabled
                    ? Component.translatable("astralsorcery.progress.perk_abilities.enable")
                            .withStyle(ChatFormatting.GREEN)
                    : Component.translatable("astralsorcery.progress.perk_abilities.disable")
                            .withStyle(ChatFormatting.RED);
            player.sendSystemMessage(Component.translatable("astralsorcery.progress.perk_abilities", status)
                    .withStyle(ChatFormatting.GRAY));
        });
        ctx.get().setPacketHandled(true);
    }

    public enum Option {
        DISABLE_PERK_ABILITIES
    }
}
