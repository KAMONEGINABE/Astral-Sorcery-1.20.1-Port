/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.cmd;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandConstellation;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandMaximizeAll;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandProgress;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandSerialize;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

/**
 * The main {@code /astralsorcery} (alias {@code /as}) command tree.
 * Provides subcommands for inspecting and modifying player progression,
 * starlight network state, and perk data.
 *
 * <p>Registered on the Forge event bus via {@link RegisterCommandsEvent}.</p>
 *
 * <p>1.16 -> 1.20 changes:
 * Brigadier API is stable. CommandSource -> CommandSourceStack.
 * ServerPlayerEntity -> ServerPlayer. ServerWorld -> ServerLevel.</p>
 */
public class CommandAstralSorcery {

    @SubscribeEvent
    public void onRegisterCommands(@Nonnull RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        var root = Commands.literal("astralsorcery")
                .then(buildProgress())
                .then(buildReset())
                .then(buildAttune())
                .then(buildExp())
                .then(buildNetwork())
                .then(CommandConstellation.register())
                .then(CommandMaximizeAll.register())
                .then(CommandProgress.register())
                .then(CommandSerialize.register());

        LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
        dispatcher.register(Commands.literal("as").redirect(node));
    }

    // ---- /astralsorcery progress ----

    @Nonnull
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildProgress() {
        return Commands.literal("progress")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerProgress progress = PlayerProgressHelper.getProgress(player);
                    if (progress == null) {
                        ctx.getSource().sendFailure(Component.literal("No progress data found."));
                        return 0;
                    }

                    PlayerPerkData perkData = progress.getPerkData();
                    int level = perkData.getPerkLevel(player, LogicalSide.SERVER);
                    int available = perkData.getAvailablePerkPoints(player, LogicalSide.SERVER);
                    ResourceLocation attunement = progress.getAttunedConstellation();

                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "--- Astral Sorcery Progress ---"), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Tier: " + progress.getTierReached().name()), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Constellation: " + (attunement != null ? attunement.toString() : "none")), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Perk Level: " + level + " (exp: " + (long) perkData.getPerkExp() + ")"), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Perk Points: " + available + " available"), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Constellations discovered: " + progress.getDiscoveredConstellations().size()),
                            false);

                    return 1;
                });
    }

    // ---- /astralsorcery reset [player] ----

    @Nonnull
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildReset() {
        return Commands.literal("reset")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> doReset(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player())
                        .executes(ctx -> doReset(ctx.getSource(),
                                net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player"))));
    }

    private static int doReset(CommandSourceStack src, ServerPlayer target) {
        hellfirepvp.astralsorcery.common.data.research.ResearchManager.wipeProgress(target);
        src.sendSuccess(() -> Component.literal("Wiped " + target.getGameProfile().getName() + "'s Astral Sorcery progress."), true);
        return 1;
    }

    // ---- /astralsorcery attune <constellation> [player] ----

    @Nonnull
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildAttune() {
        return Commands.literal("attune")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("constellation", ResourceLocationArgument.id())
                        .executes(ctx -> doAttune(ctx.getSource(),
                                ctx.getSource().getPlayerOrException(),
                                ResourceLocationArgument.getId(ctx, "constellation")))
                        .then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player())
                                .executes(ctx -> doAttune(ctx.getSource(),
                                        net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player"),
                                        ResourceLocationArgument.getId(ctx, "constellation")))));
    }

    private static int doAttune(CommandSourceStack src, ServerPlayer target, ResourceLocation constellation) {
        hellfirepvp.astralsorcery.common.data.research.ResearchManager.attuneTo(target, constellation);
        src.sendSuccess(() -> Component.literal("Attuned " + target.getGameProfile().getName() + " to " + constellation), true);
        return 1;
    }

    // ---- /astralsorcery exp <player> <exp> ----

    @Nonnull
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildExp() {
        return Commands.literal("exp")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("exp", LongArgumentType.longArg(0))
                                .executes(ctx -> doExp(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                        LongArgumentType.getLong(ctx, "exp")))));
    }

    private static int doExp(CommandSourceStack src, ServerPlayer target, long exp) {
        if (!ResearchManager.setExp(target, exp)) {
            src.sendFailure(Component.literal("Failed! Player specified doesn't seem to have a research progress!"));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Success! Player exp has been set to " + exp)
                .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    // ---- /astralsorcery network ----

    @Nonnull
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildNetwork() {
        return Commands.literal("network")
                .executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    WorldNetworkHandler handler = WorldNetworkHandler.getOrCreate(level);

                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "--- Starlight Network (" + level.dimension().location() + ") ---"),
                            false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Nodes: " + (handler.getGraph().getSources().size() + handler.getGraph().getLensCount())), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Links: " + handler.getGraph().getLinkCount()), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Sources: " + handler.getGraph().getSources().size()), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Lenses and prisms: " + handler.getGraph().getLensCount()), false);

                    return 1;
                });
    }
}
