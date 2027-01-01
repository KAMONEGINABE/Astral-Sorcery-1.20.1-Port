package hellfirepvp.astralsorcery.mixin.client;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a screen keep the mouse grabbed: {@link MouseHandler#grabMouse()} would close it. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    @Accessor("mouseGrabbed")
    void astralSorcery$setMouseGrabbed(boolean grabbed);

    @Accessor("ignoreFirstMove")
    void astralSorcery$setIgnoreFirstMove(boolean ignore);
}
