/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal.perk;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.screen.journal.perk.PerkDrawBatch.Layer;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.AllocationStatus;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeConstellation;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeGem;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeMajor;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import java.awt.Color;

/** Draws the points of the perk tree. */
@OnlyIn(Dist.CLIENT)
public final class PerkPointRenderer {

    private PerkPointRenderer() {}

    /** @return half the width of the area the perk takes up */
    public static float render(PerkDrawBatch batch, PerkTreePoint<?> point, AllocationStatus status, long frame,
                               float x, float y, float scale) {
        float size = point.getRenderSize() * scale;
        float reach = size;
        if (point instanceof PerkTreeConstellation<?> cst) {
            reach = cst.getPerkSpriteSize() * scale;
            float halo = status.isAllocated() ? reach * 1.3F : reach;
            batch.add(haloLayer(status), frame, x, y, halo, 1F, 1F, 1F, 0.85F);
        } else if (point instanceof PerkTreeMajor<?> || point instanceof PerkTreeGem<?>) {
            float halo = status.isAllocated() ? size * 1.2F : size * 0.8F;
            batch.add(haloLayer(status), frame, x, y, halo, 1F, 1F, 1F, 0.85F);
        }
        batch.add(perkLayer(status), frame, x, y, size, 1F, 1F, 1F, 1F);
        return reach;
    }

    /** What goes on top of all sprites: constellations and socketed gems. */
    public static void renderOverlay(GuiGraphics graphics, PerkTreePoint<?> point, float x, float y, float scale) {
        if (point instanceof PerkTreeConstellation<?> cstPoint) {
            IConstellation cst = cstPoint.getAssociatedConstellation();
            if (cst != null && ResearchHelper.getClientProgress().hasConstellationDiscovered(cst)) {
                float size = cstPoint.getPerkSpriteSize() * scale * 0.85F;
                RenderingConstellationUtils.renderConstellationIntoGUI(graphics, Color.WHITE, cst,
                        x - size, y - size, size * 2F, size * 2F, 3F * scale, () -> 0.8F);
            }
        } else if (point.getPerk() instanceof GemSocketPerk socket) {
            ItemStack gem = socket.getContainedItem(Minecraft.getInstance().player, LogicalSide.CLIENT);
            if (!gem.isEmpty()) {
                PoseStack pose = graphics.pose();
                pose.pushPose();
                pose.translate(x - 8F * scale, y - 8F * scale, -50F);
                pose.scale(scale, scale, 1F);
                graphics.renderItem(gem, 0, 0);
                pose.popPose();
            }
        }
    }

    private static Layer perkLayer(AllocationStatus status) {
        return status.isAllocated() ? Layer.PERK_ACTIVE
                : status == AllocationStatus.UNLOCKABLE ? Layer.PERK_ACTIVATEABLE : Layer.PERK_INACTIVE;
    }

    private static Layer haloLayer(AllocationStatus status) {
        return status.isAllocated() ? Layer.HALO_ACTIVE
                : status == AllocationStatus.UNLOCKABLE ? Layer.HALO_ACTIVATEABLE : Layer.HALO_INACTIVE;
    }
}
