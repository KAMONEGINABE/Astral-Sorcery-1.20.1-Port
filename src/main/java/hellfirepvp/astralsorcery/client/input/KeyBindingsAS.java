/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.input;

import net.minecraftforge.client.settings.KeyConflictContext;
import com.mojang.blaze3d.platform.InputConstants;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktToggleClientOption;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/**
 * Astral Sorcery keybinds for accessing mod screens.
 *
 * <p>1.16 → 1.20:
 * {@code KeyBinding} → {@code KeyMapping}.
 * Registration via {@code RegisterKeyMappingsEvent} (mod bus event).
 * Input check via {@code InputConstants.Type.KEYSYM}.
 * Key consumption pattern unchanged.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class KeyBindingsAS {

    private KeyBindingsAS() {}

    private static final String CATEGORY = "Astral Sorcery";

    /** Turns perks and the abilities of infused tools off and on again. */
    public static final KeyMapping DISABLE_PERK_ABILITIES = new KeyMapping(
            "key.astralsorcery.disable_perk_abilities",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY);

    // =========================================================================
    // Registration (mod bus event)
    // =========================================================================

    /**
     * Register all keybinds. Called from ClientProxy via mod bus listener.
     */
    public static void register(@Nonnull RegisterKeyMappingsEvent event) {
        event.register(DISABLE_PERK_ABILITIES);
    }

    // =========================================================================
    // Input handling (forge bus event, handled by ClientRenderEventHandler)
    // =========================================================================

    /**
     * Process keybind presses during client tick.
     * Must be called from a client tick event handler.
     */
    public static void handleInput() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        while (DISABLE_PERK_ABILITIES.consumeClick()) {
            PacketChannel.sendToServer(new PktToggleClientOption(PktToggleClientOption.Option.DISABLE_PERK_ABILITIES));
        }
    }
}
