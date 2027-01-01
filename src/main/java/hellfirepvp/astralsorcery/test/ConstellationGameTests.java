/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.common.base.MoonPhase;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IConstellationSpecialShowup;
import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.star.StarConnection;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgressManager;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.util.MiscUtils;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Tests for the constellations, when they are in the sky, and how players get to know them. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class ConstellationGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    @GameTest(template = PLATFORM)
    public void testConstellationsAreComplete(GameTestHelper helper) {
        helper.assertTrue(ConstellationRegistry.getAllConstellations().size() == 16, "There are 16 constellations");
        for (IConstellation cst : ConstellationRegistry.getAllConstellations()) {
            Set<Object> connected = new HashSet<>();
            for (StarConnection connection : cst.getStarConnections()) {
                connected.add(connection.from);
                connected.add(connection.to);
            }
            helper.assertTrue(connected.containsAll(cst.getStars()), "All stars are connected: " + cst);
            helper.assertTrue(cst.getConstellationSignatureItems().size() == 4, "4 signature items: " + cst);
            helper.assertTrue(cst.getConstellationSignatureItems().stream().noneMatch(i -> i.getItems().length == 0),
                    "Signature items exist: " + cst);
        }
        helper.succeed();
    }

    /** Bright and dim ones are up 5 of 8 phases, faint ones in theirs. Eclipse and moon decide the other two. */
    @GameTest(template = PLATFORM)
    public void testConstellationsFollowTheMoon(GameTestHelper helper) {
        WorldContext ctx = SkyHandler.getContext(helper.getLevel());
        helper.assertTrue(ctx != null, "Level should have a sky");
        helper.assertTrue(ctx.getSeed() == MiscUtils.getRandomWorldSeed(helper.getLevel()),
                "Server must use the seed it sends to clients");
        helper.assertTrue(ConstellationRegistry.getSpecialShowupConstellations().size() == 2
                        && ConstellationsAS.HOROLOGIUM instanceof IConstellationSpecialShowup
                        && ConstellationsAS.PELOTRIO instanceof IConstellationSpecialShowup,
                "Horologium and Pelotrio have special conditions");

        for (IConstellation cst : ConstellationRegistry.getAllConstellations()) {
            long phases = Arrays.stream(MoonPhase.values())
                    .filter(phase -> ctx.getConstellationHandler().isActiveInPhase(cst, phase)).count();
            long expected = cst instanceof IConstellationSpecialShowup ? 0
                    : cst instanceof IMinorConstellation ? (cst == ConstellationsAS.ALCARA ? 2 : 3) : 5;
            helper.assertTrue(phases == expected, cst + " is up in " + phases + " phases instead of " + expected);
        }

        MoonPhase today = MoonPhase.fromWorld(helper.getLevel());
        for (IConstellation cst : ConstellationRegistry.getAllConstellations()) {
            helper.assertTrue(ctx.getActiveCelestialsHandler().getActiveConstellations().contains(cst)
                            == ctx.getConstellationHandler().isActiveCurrently(cst, today),
                    "Sky should show what is active: " + cst);
            if (cst instanceof IWeakConstellation && ctx.getConstellationHandler().isActiveCurrently(cst, today)) {
                helper.assertTrue(ctx.getDistributionHandler().getDistribution(cst) >= 0F, "Distribution: " + cst);
            }
        }
        // Constellations after the special ones used to be skipped
        float sum = 0F;
        for (IConstellation cst : new IConstellation[] {ConstellationsAS.OCTANS, ConstellationsAS.BOOTES,
                ConstellationsAS.FORNAX, ConstellationsAS.DISCIDIA, ConstellationsAS.LUCERNA}) {
            sum += ctx.getDistributionHandler().getDistribution(cst);
        }
        helper.assertTrue(sum > 0F, "Constellations should have starlight");
        helper.succeed();
    }

    /** Papers only teach what a constellation looks like. */
    @GameTest(template = PLATFORM)
    public void testPaperMemorizesWithoutDiscovering(GameTestHelper helper) {
        ServerPlayer player = joinPlayer(helper);
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        helper.assertTrue(progress != null, "Player should have progress");

        Set<ResourceLocation> papers = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            ItemStack paper = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
            paper.inventoryTick(helper.getLevel(), player, 0, false);
            ResourceLocation key = ItemConstellationPaper.getConstellation(paper);
            helper.assertTrue(key != null
                            && ConstellationRegistry.getConstellation(key) instanceof IMajorConstellation,
                    "New players get bright constellations, not " + key);
            papers.add(key);
        }
        helper.assertTrue(papers.size() == 5, "Papers shouldn't repeat what the player has seen");
        helper.assertTrue(progress.getSeenConstellations().equals(papers), "Player should remember the papers");
        helper.assertTrue(progress.getDiscoveredConstellations().isEmpty(), "Papers must not discover anything");

        ItemStack blank = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
        blank.inventoryTick(helper.getLevel(), player, 0, false);
        helper.assertTrue(ItemConstellationPaper.getConstellation(blank) == null, "Nothing left to show");

        ItemStack dim = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
        ItemConstellationPaper.setConstellation(dim, ConstellationsAS.BOOTES.getRegistryName());
        dim.inventoryTick(helper.getLevel(), player, 0, false);
        helper.assertTrue(!progress.hasSeen(ConstellationsAS.BOOTES.getRegistryName()),
                "Dim constellations need an attuned player");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static ServerPlayer joinPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "stargazer"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
    }
}
