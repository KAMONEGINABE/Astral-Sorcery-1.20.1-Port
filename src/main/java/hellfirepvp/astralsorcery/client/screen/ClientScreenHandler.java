/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalPerkTree;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalProgression;
import hellfirepvp.astralsorcery.client.util.sound.ClientSoundHelper;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Client-side helper for opening Astral Sorcery GUI screens.
 * All methods here must only be called on the client (Dist.CLIENT).
 *
 * <p>This class exists so that common-side code (blocks, items) can
 * reference screen-opening functionality through a proxy pattern
 * without directly importing client-only screen classes.</p>
 *
 * <p>1.16 → 1.20: Minecraft.getInstance().setScreen() stable.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class ClientScreenHandler {

    private ClientScreenHandler() {}

    /** Opens the view through a telescope. */
    public static void openTelescopeScreen(@Nonnull BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(pos) instanceof BlockEntityTelescope telescope) {
            Minecraft.getInstance().setScreen(new ScreenTelescope(telescope));
        }
    }

    /** Opens the view through the looking glass. */
    public static void openHandTelescopeScreen() {
        Minecraft.getInstance().setScreen(new ScreenHandTelescope());
    }

    /**
     * Opens the perk tree screen.
     * Called when the player opens the perk allocation UI.
     */
    public static void openPerkTreeScreen() {
        Minecraft.getInstance().setScreen(new ScreenJournalPerkTree());
    }

    /**
     * Opens the journal/knowledge screen.
     * Called from the journal item or key binding.
     */
    public static void openJournalScreen() {
        Minecraft.getInstance().setScreen(ScreenJournalProgression.getJournalInstance());
    }

    /**
     * Opens the constellation paper reading screen.
     * Called from ItemConstellationPaper.use() on the client side.
     */
    public static void openConstellationPaperScreen(@Nonnull IConstellation constellation) {
        ClientSoundHelper.playSoundClient(SoundsAS.GUI_JOURNAL_PAGE.get(), 1F, 1F);
        Minecraft.getInstance().setScreen(new ScreenConstellationPaper(constellation));
    }

    /**
     * Opens the refraction table engraving screen.
     * Called from BlockRefractionTable when right-clicked with empty hand.
     */
    public static void openRefractionTableScreen(@Nonnull BlockEntityRefractionTable tile) {
        Minecraft.getInstance().setScreen(new ScreenRefractionTable(tile));
    }
}
