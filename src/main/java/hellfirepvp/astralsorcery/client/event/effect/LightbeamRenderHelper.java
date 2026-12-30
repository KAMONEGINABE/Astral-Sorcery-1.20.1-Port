/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.event.effect;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.data.config.ClientConfig;
import hellfirepvp.astralsorcery.common.starlight.ClientStarlightNetworkCache;
import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

/**
 * Every 48 client ticks, spawns {@link hellfirepvp.astralsorcery.client.effect.FXLightbeam}
 * effects along each starlight link. The beams leaving a lens or prism are tinted when it
 * has a colored lens installed.
 *
 * 1.16 → 1.20: ITickHandler → @SubscribeEvent on ClientTickEvent,
 * SyncDataHolder/ClientLightConnections → ClientStarlightNetworkCache,
 * getDistanceSq → distanceToSqr, getEntityWorld → level.
 */
@OnlyIn(Dist.CLIENT)
public class LightbeamRenderHelper {

    private int ticksExisted = 0;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getInstance().isPaused()) return;
        if (!ClientConfig.CONFIG.renderStarlightBeams.get()) return;

        if (++ticksExisted < 48) return;
        ticksExisted = 0;

        Minecraft mc = Minecraft.getInstance();
        Entity renderView = mc.getCameraEntity();
        if (renderView == null) renderView = mc.player;
        if (renderView == null) return;
        ClientLevel level = mc.level;
        if (level == null) return;

        double maxDistSq = ClientConfig.CONFIG.besrRenderDistance.get();
        maxDistSq = maxDistSq * maxDistSq;

        final Entity view = renderView;
        final double distSqLimit = maxDistSq;

        // Several sources can share links, e.g. when they feed the same lens
        Set<TransmissionLink> links = new HashSet<>();
        ClientStarlightNetworkCache.getAllSources().values().forEach(data -> links.addAll(data.links()));

        for (TransmissionLink link : links) {
            Vec3 from = Vec3.atCenterOf(link.getFrom());
            if (from.distanceToSqr(view.position()) > distSqLimit) continue;

            Vec3 to = Vec3.atCenterOf(link.getTo());
            Color beamColor = getBeamColor(level.getBlockEntity(link.getFrom()));
            EffectHelper.starlightLinkBeam(from, to, beamColor != null ? beamColor : Color.WHITE);
        }
    }

    /** Color of the beams leaving a lens or prism with a colored lens installed, otherwise null. */
    @Nullable
    private static Color getBeamColor(@Nullable BlockEntity tile) {
        if (tile instanceof BlockEntityLens lens) {
            return lens.getBeamColor();
        }
        return tile instanceof BlockEntityPrism prism ? prism.getBeamColor() : null;
    }
}
