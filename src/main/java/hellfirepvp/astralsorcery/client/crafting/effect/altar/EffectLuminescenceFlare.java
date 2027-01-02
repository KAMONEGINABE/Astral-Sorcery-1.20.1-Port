package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectManager;
import hellfirepvp.astralsorcery.client.effect.FXSpritePlane;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.WeakHashMap;

/** A large glow on the ground below the altar. */
@OnlyIn(Dist.CLIENT)
public class EffectLuminescenceFlare extends AltarRecipeEffect {

    private final Map<BlockEntityAltar, FXSpritePlane> flares = new WeakHashMap<>();

    private static boolean isCrafting(@Nonnull BlockEntityAltar altar, @Nonnull ResourceLocation recipe) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        return !altar.isRemoved() && altar.getLevel() == Minecraft.getInstance().level && craft != null
                && craft.getState() == ActiveSimpleAltarRecipe.CraftState.ACTIVE
                && recipe.equals(craft.getRecipe().getId());
    }

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null || state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        FXSpritePlane flare = flares.get(altar);
        if (flare != null && !flare.isDead()) return;
        ResourceLocation recipe = craft.getRecipe().getId();
        flare = new FXSpritePlane(Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, 0.04, 0),
                TexturesAS.TEX_CRAFT_FLARE.getKey(), 8, 8, () -> isCrafting(altar, recipe)).setRotation(0);
        flare.setScale(9F).setAlpha(0.65F).setColor(ColorsAS.EFFECT_CRAFT_FLARE);
        flares.put(altar, EffectManager.getInstance().spawn(flare));
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
