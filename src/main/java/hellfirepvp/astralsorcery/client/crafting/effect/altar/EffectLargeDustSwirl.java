package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Five narrow and five wide streams that swing around the altar and flow into it. */
@OnlyIn(Dist.CLIENT)
public class EffectLargeDustSwirl extends AltarRecipeEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        Vec3 center = Vec3.atBottomCenterOf(altar.getBlockPos());
        double swing = Math.sin(getClientTick() % 200L / 200D * 2 * Math.PI);
        for (int i = 0; i < 5; i++) {
            float scale = 0.15F + RAND.nextFloat() * 0.4F;
            boolean isInnerWhite = RAND.nextInt(3) == 0;
            particleInwards(center.add(0, 1.1, 0), -Math.toRadians(i * 72D + swing * 110D), 2.5, 0.09,
                    isInnerWhite ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE, isInnerWhite ? scale * 1.3F : scale);

            boolean isOuterWhite = RAND.nextInt(3) == 0;
            particleInwards(center.add(0, 0.1, 0), Math.toRadians(i * 72D + swing * 180D), 5, 0.15,
                    isOuterWhite ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE,
                    isOuterWhite ? scale * 1.3F : 0.27F + RAND.nextFloat() * 0.4F).setMaxAge(50);
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
