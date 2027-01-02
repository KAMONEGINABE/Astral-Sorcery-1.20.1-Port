package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Sparkles that rise around the pillars of the altar. */
@OnlyIn(Dist.CLIENT)
public class EffectPillarSparkle extends AltarRecipeEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        double reach = pillarReach(altar.getAltarType()) + 1;
        for (int i = 0; i < 3; i++) {
            Vec3 pos = Vec3.atLowerCornerOf(altar.getBlockPos()).add(
                    (RAND.nextBoolean() ? reach : -reach) - 0.3 + 1.6 * RAND.nextFloat(),
                    RAND.nextFloat() * pillarHeight(altar.getAltarType()),
                    (RAND.nextBoolean() ? reach : -reach) - 0.3 + 1.6 * RAND.nextFloat());
            fadingParticle(pos, Color.WHITE, 0.2F + RAND.nextFloat() * 0.4F)
                    .setGravity(-0.001F - RAND.nextFloat() * 0.002F);
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
