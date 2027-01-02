package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** Five streams that swing back and forth around the altar and flow into it. */
@OnlyIn(Dist.CLIENT)
public class EffectFocusDustSwirl extends AltarRecipeEffect implements IFocusEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null || state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        Vec3 center = Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, 0.1, 0);
        double swing = Math.sin(getClientTick() % 180L / 180D * 2 * Math.PI) * 70D;
        for (int i = 0; i < 5; i++) {
            particleInwards(center, Math.toRadians(i * 72D + swing), 3.5, 0.07, getFocusColor(craft, RAND),
                    0.25F + RAND.nextFloat() * 0.7F).setMaxAge(50);
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
