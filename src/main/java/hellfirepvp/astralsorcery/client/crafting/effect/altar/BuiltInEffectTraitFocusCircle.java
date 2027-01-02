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

/** Two rings of sparkles around the altar. */
@OnlyIn(Dist.CLIENT)
public class BuiltInEffectTraitFocusCircle extends AltarRecipeEffect {

    private static void playRing(@Nonnull BlockEntityAltar altar, float radius, float height) {
        Vec3 offset = new Vec3(randomOffset(1F), 0, randomOffset(1F)).normalize()
                .scale(radius + RAND.nextFloat() * 0.5F);
        Vec3 pos = Vec3.atBottomCenterOf(altar.getBlockPos())
                .add(offset.x, height + RAND.nextFloat() * 0.4F, offset.z);
        fadingParticle(pos, Color.WHITE, 0.1F + RAND.nextFloat() * 0.2F);
    }

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        if (RAND.nextInt(4) == 0) {
            fadingParticle(randomGroundPosition(altar, 0.01), Color.WHITE, 0.15F + RAND.nextFloat() * 0.2F);
        }
        playRing(altar, 1.3F, 2F);
        playRing(altar, 2F, 1.1F);
        playRing(altar, 2F, 1.1F);
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
