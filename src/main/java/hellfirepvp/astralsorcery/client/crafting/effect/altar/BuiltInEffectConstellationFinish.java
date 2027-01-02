package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectManager;
import hellfirepvp.astralsorcery.client.effect.FXSpritePlane;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** A burst on the ground when an item is finished. */
@OnlyIn(Dist.CLIENT)
public class BuiltInEffectConstellationFinish extends AltarRecipeEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {}

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {
        FXSpritePlane burst = new FXSpritePlane(Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, 0.05, 0),
                TexturesAS.TEX_CRAFT_BURST.getKey(), 8, 6, () -> true).setRotation(RAND.nextInt(360));
        burst.setScale(5 + RAND.nextInt(2)).setMaxAge(40);
        EffectManager.getInstance().spawn(burst);
    }
}
