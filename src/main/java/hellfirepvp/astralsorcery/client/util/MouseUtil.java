package hellfirepvp.astralsorcery.client.util;

import com.mojang.blaze3d.platform.InputConstants;
import hellfirepvp.astralsorcery.mixin.client.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Switches between a free cursor and looking around while a screen stays open. */
@OnlyIn(Dist.CLIENT)
public final class MouseUtil {

    private MouseUtil() {}

    public static void ungrab() {
        Minecraft.getInstance().mouseHandler.releaseMouse();
    }

    /** As {@link MouseHandler#grabMouse()}, but without closing the current screen. */
    public static void grab() {
        Minecraft mc = Minecraft.getInstance();
        MouseHandler mouse = mc.mouseHandler;
        if (mouse.isMouseGrabbed() || !mc.isWindowActive()
                || !(mouse instanceof MouseHandlerAccessor accessor)) return;
        accessor.astralSorcery$setMouseGrabbed(true);
        accessor.astralSorcery$setIgnoreFirstMove(true);
        InputConstants.grabOrReleaseMouse(mc.getWindow().getWindow(), InputConstants.CURSOR_DISABLED,
                mc.getWindow().getScreenWidth() / 2D, mc.getWindow().getScreenHeight() / 2D);
    }
}
