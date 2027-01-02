package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.Map;
import java.util.WeakHashMap;

/** Two turning rings above the altar which the light around it flows into. */
@OnlyIn(Dist.CLIENT)
public class EffectVortexPlane extends AltarRecipeEffect {

    private final Map<BlockEntityAltar, TurningRing[]> rings = new WeakHashMap<>();

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (altar.getActiveRecipe() == null || state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        Vec3 target = Vec3.atBottomCenterOf(altar.getBlockPos()).add(focusRelayOffset(altar.getAltarType()));
        for (TurningRing ring : rings.computeIfAbsent(altar, a -> new TurningRing[]{
                new TurningRing(1.2F), new TurningRing(1.6F)})) {
            for (int i = 0; i < 3; i++) {
                EntityVisualFX fx = fadingParticle(target, Color.WHITE, 0.15F + RAND.nextFloat() * 0.1F);
                fx.setMotion(randomOffset(0.005F), randomOffset(0.005F), randomOffset(0.005F))
                        .setMaxAge(20 + RAND.nextInt(15));
                ring.attach(fx);
            }
        }
        for (int i = 0; i < 2; i++) {
            Vec3 pos = randomGroundPosition(altar, 0.02);
            Vec3 motion = target.subtract(pos).normalize().scale(0.1);
            fadingParticle(pos, Color.WHITE, 0.2F + RAND.nextFloat() * 0.1F).setMotion(motion.x, motion.y, motion.z);
        }
        for (int i = 0; i < 2; i++) {
            Vec3 offset = new Vec3(randomOffset(1F), randomOffset(1F), randomOffset(1F)).scale(4);
            Vec3 motion = offset.scale(-offset.length() / 250D);
            particle(target.add(offset), Color.WHITE, 0.2F + RAND.nextFloat() * 0.1F)
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
