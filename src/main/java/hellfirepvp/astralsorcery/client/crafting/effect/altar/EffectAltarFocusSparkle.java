package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** Sparkles on the ground in the color of the constellation the recipe needs. */
@OnlyIn(Dist.CLIENT)
public class EffectAltarFocusSparkle extends AltarRecipeEffect implements IFocusEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null) return;

        fadingParticle(randomGroundPosition(altar, 0), getFocusColor(craft, RAND), 0.1F + RAND.nextFloat() * 0.2F)
                .setMaxAge(50);
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
