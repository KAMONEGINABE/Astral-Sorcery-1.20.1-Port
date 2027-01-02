package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Columns of light that shoot up around the altar and scatter. */
@OnlyIn(Dist.CLIENT)
public class EffectLiquidBurst extends AltarRecipeEffect {

    private static final float HEIGHT = 5F;

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE || getClientTick() % 10L != 0L || RAND.nextBoolean()) {
            return;
        }

        Vec3 from = Vec3.atBottomCenterOf(altar.getBlockPos()).add(randomOffset(3F), 0, randomOffset(3F));
        EntityVisualFX beam = EffectHelper.lightbeam(from, from.add(0, HEIGHT, 0), Color.WHITE, 0.8F, 20);
        beam.setAlphaController(fx -> fx.setAlpha(1F - fx.getAgeProgress()));
        for (int i = 0; i < 170; i++) {
            float height = RAND.nextFloat();
            float speed = 0.08F * (1F - height);
            fadingParticle(from.add(0, HEIGHT * height, 0),
                    RAND.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE, 0.2F + RAND.nextFloat() * 0.1F, 1F)
                    .setMotion(randomOffset(speed), 0, randomOffset(speed))
                    .setMaxAge(20 + RAND.nextInt(5));
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
