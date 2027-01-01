/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal.perk;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import hellfirepvp.astralsorcery.client.lib.SpritesAS;
import hellfirepvp.astralsorcery.client.resource.SpriteSheetResource;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Tuple;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Collects the sprites of the perk tree, so that each texture is drawn once per frame and the
 * layers stay in order however the perks follow one another.
 */
@OnlyIn(Dist.CLIENT)
public class PerkDrawBatch {

    /** In drawing order. */
    public enum Layer {
        PERK_INACTIVE(() -> SpritesAS.SPR_PERK_INACTIVE),
        PERK_ACTIVE(() -> SpritesAS.SPR_PERK_ACTIVE),
        PERK_ACTIVATEABLE(() -> SpritesAS.SPR_PERK_ACTIVATEABLE),
        HALO_INACTIVE(() -> SpritesAS.SPR_PERK_HALO_INACTIVE),
        HALO_ACTIVE(() -> SpritesAS.SPR_PERK_HALO_ACTIVE),
        HALO_ACTIVATEABLE(() -> SpritesAS.SPR_PERK_HALO_ACTIVATEABLE),
        SEAL(() -> SpritesAS.SPR_PERK_SEAL),
        SEARCH(() -> SpritesAS.SPR_PERK_HALO_INACTIVE),
        SEAL_BREAK(() -> SpritesAS.SPR_PERK_SEAL_BREAK),
        UNLOCK(() -> SpritesAS.SPR_PERK_UNLOCK);

        private final Supplier<SpriteSheetResource> sprite;

        Layer(Supplier<SpriteSheetResource> sprite) {
            this.sprite = sprite;
        }

        public SpriteSheetResource getSprite() {
            return sprite.get();
        }
    }

    private record Quad(float x, float y, float size, float u, float v, float r, float g, float b, float a) {}

    private final Map<Layer, List<Quad>> quads = new EnumMap<>(Layer.class);

    /** Adds a square sprite centered on x, y that reaches halfSize to each side. */
    public void add(Layer layer, long frame, float x, float y, float halfSize, float r, float g, float b, float a) {
        Tuple<Float, Float> uv = layer.getSprite().getUVOffset(frame);
        quads.computeIfAbsent(layer, l -> new ArrayList<>())
                .add(new Quad(x - halfSize, y - halfSize, halfSize * 2F, uv.getA(), uv.getB(), r, g, b, a));
    }

    public void draw(Matrix4f matrix) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        quads.forEach((layer, list) -> {
            SpriteSheetResource sprite = layer.getSprite();
            float uw = sprite.getUWidth();
            float vw = sprite.getVWidth();
            RenderSystem.setShaderTexture(0, sprite.getResource().getKey());
            BufferBuilder buf = Tesselator.getInstance().getBuilder();
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            for (Quad q : list) {
                buf.vertex(matrix, q.x, q.y + q.size, 0).color(q.r, q.g, q.b, q.a).uv(q.u, q.v + vw).endVertex();
                buf.vertex(matrix, q.x + q.size, q.y + q.size, 0).color(q.r, q.g, q.b, q.a).uv(q.u + uw, q.v + vw).endVertex();
                buf.vertex(matrix, q.x + q.size, q.y, 0).color(q.r, q.g, q.b, q.a).uv(q.u + uw, q.v).endVertex();
                buf.vertex(matrix, q.x, q.y, 0).color(q.r, q.g, q.b, q.a).uv(q.u, q.v).endVertex();
            }
            BufferUploader.drawWithShader(buf.end());
        });
        RenderSystem.disableBlend();
    }
}
