package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Beams of light that rise around the altar. */
@OnlyIn(Dist.CLIENT)
public class EffectAltarDefaultLightbeams extends AltarRecipeEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE || RAND.nextInt(8) != 0) return;

        float range = (float) pillarReach(altar.getAltarType()) * 0.85F;
        Vec3 from = Vec3.atBottomCenterOf(altar.getBlockPos()).add(randomOffset(range), -0.6, randomOffset(range));
        EffectHelper.lightbeam(from, from.add(0, 5F + RAND.nextFloat() * 3F, 0), Color.WHITE, 1F,
                40 + RAND.nextInt(30));
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
