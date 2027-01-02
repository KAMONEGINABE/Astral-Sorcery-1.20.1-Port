/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.cmd;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.LiteralCommandNode;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandAttune;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandConstellation;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandExp;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandReset;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandMaximizeAll;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandProgress;
import hellfirepvp.astralsorcery.common.cmd.sub.CommandSerialize;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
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
                .then(CommandReset.register())
                .then(CommandAttune.register())
                .then(CommandExp.register())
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
