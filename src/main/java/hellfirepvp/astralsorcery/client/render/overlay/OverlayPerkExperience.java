/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.overlay;

import com.mojang.blaze3d.systems.RenderSystem;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.base.PerkExperienceRevealer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.fml.LogicalSide;

/**
 * Renders a vertical perk experience bar on the left edge of the screen.
 * Shown when the player holds a {@link PerkExperienceRevealer} item and is
 * attuned. Fades in/out over {@link #FADE_TICKS} ticks.
 *
 * 1.16 → 1.20: RenderGameOverlayEvent → IGuiOverlay,
 * fontRenderer → font, StringTextComponent → Component,
 * GL11 vertex batching → GuiGraphics.blit / drawString.
 */
@OnlyIn(Dist.CLIENT)
public class OverlayPerkExperience implements IGuiOverlay {

    public static final OverlayPerkExperience INSTANCE = new OverlayPerkExperience();

    private static final ResourceLocation TEX_FRAME =
            AstralSorcery.key("textures/gui/overlay/exp_frame.png");
    private static final ResourceLocation TEX_BAR =
            AstralSorcery.key("textures/gui/overlay/exp_bar.png");

    // Layout constants matching the 1.16 design
    private static final int FRAME_X      =  0;
    private static final int FRAME_Y      =  5;
    private static final int FRAME_WIDTH  = 32;
    private static final int FRAME_HEIGHT = 128;
    private static final float BAR_Y      = 27.5F; // bar top on the screen
    private static final int BAR_HEIGHT   = 78;   // bar drawable area
    private static final int TEXT_CENTER_X = 15;
    private static final int TEXT_Y        = 94;
    private static final float TEXT_SCALE  = 1.2F;

    private static final int FADE_TICKS  = 15;
    private static final float FADE_STEP = 1f / FADE_TICKS;

    private int   revealTicks      = 0;
    private float visibilityReveal = 0f;

    private OverlayPerkExperience() {}

    // ---- Tick (called from ClientRenderEventHandler) ----

    public void tick() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            for (ItemStack stack : player.getHandSlots()) {
                if (!stack.isEmpty() && stack.getItem() instanceof PerkExperienceRevealer revealer
                        && revealer.shouldReveal(stack)) {
                    revealExperience(20);
                    break;
                }
            }
        }

        revealTicks--;
        if (revealTicks - FADE_TICKS < 0) {
            visibilityReveal = Math.max(0f, visibilityReveal - FADE_STEP);
        } else {
            visibilityReveal = Math.min(1f, visibilityReveal + FADE_STEP);
        }
    }

    public void revealExperience(int forTicks) {
        revealTicks = forTicks;
    }

    public void resetReveal() {
        revealTicks      = 0;
        visibilityReveal = 0f;
    }

    // ---- IGuiOverlay ----

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics,
                        float partialTick, int screenWidth, int screenHeight) {
        if (visibilityReveal <= 0f) return;

        PlayerProgress progress = ResearchHelper.getClientProgress();
        Player player = Minecraft.getInstance().player;
        if (player == null || !progress.isAttuned()) return;

        float perc    = progress.getPerkData().getPercentToNextLevel(player, LogicalSide.CLIENT);
        int   level   = progress.getPerkData().getPerkLevel(player, LogicalSide.CLIENT);
        int   barHeight = (int) (BAR_HEIGHT * perc);

        RenderSystem.enableBlend();

        // Frame
        RenderSystem.setShaderColor(1f, 1f, 1f, visibilityReveal * 0.9f);
        graphics.blit(TEX_FRAME, FRAME_X, FRAME_Y, 0, 0,
                FRAME_WIDTH, FRAME_HEIGHT, FRAME_WIDTH, FRAME_HEIGHT);

        // Bar fill (bottom-up): take the bottom `barHeight` pixels of the texture
        if (barHeight > 0) {
            int vOffset = BAR_HEIGHT - barHeight;
            RenderSystem.setShaderColor(1f, 0.9f, 0f, visibilityReveal * 0.9f);
            graphics.pose().pushPose();
            graphics.pose().translate(0F, BAR_Y, 0F);
            graphics.blit(TEX_BAR, FRAME_X, vOffset, 0, vOffset,
                    FRAME_WIDTH, barHeight, FRAME_WIDTH, BAR_HEIGHT);
            graphics.pose().popPose();
        }

        // Level number
        String levelStr = String.valueOf(level);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        int alpha = (int) (255f * visibilityReveal);
        // The font renderer draws nearly transparent colors fully opaque
        if (alpha > 3) {
            Font font = Minecraft.getInstance().font;
            graphics.pose().pushPose();
            graphics.pose().translate(TEXT_CENTER_X - font.width(levelStr) / 2F, TEXT_Y, 0F);
            graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1F);
            graphics.drawString(font, levelStr, 0, 0, (alpha << 24) | 0x00DDDDDD, true);
            graphics.pose().popPose();
        }

        RenderSystem.disableBlend();
    }
}
