package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.util.TranslucentBufferSource;
import hellfirepvp.astralsorcery.common.crafting.helper.CraftingFocusStack;
import hellfirepvp.astralsorcery.common.crafting.helper.WrappedIngredient;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/**
 * Connects the altar with the relays it uses, and shows the item it still waits for on top of each of them.
 */
@OnlyIn(Dist.CLIENT)
public class BuiltInEffectTraitRelayHighlight extends AltarRecipeEffect {

    private static final Color RELAY_COLOR = new Color(200, 220, 255);
    private static final int BEAM_INTERVAL = 35;
    private static final float GHOST_ALPHA = 0.5F;

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null) return;

        for (CraftingFocusStack stack : craft.getFocusStacks()) {
            Vec3 relay = Vec3.atBottomCenterOf(stack.getRealPosition());
            if (altar.getTicksExisted() % BEAM_INTERVAL == 0) {
                EffectHelper.lightbeam(altarCenter(altar).add(0, 4, 0), relay.add(0, 0.1, 0),
                        RELAY_COLOR, 0.8F, BEAM_INTERVAL);
            }
            if (RAND.nextBoolean()) {
                EffectHelper.sparkleFloating(relay.add(RAND.nextFloat() - 0.5, 0, RAND.nextFloat() - 0.5),
                        RELAY_COLOR, 0.2F + RAND.nextFloat() * 0.1F, 30 + RAND.nextInt(50));
            }
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null) return;

        List<WrappedIngredient> inputs = craft.getRecipe().getRelayInputs();
        float time = altar.getTicksExisted() + partialTick;
        for (CraftingFocusStack stack : craft.getFocusStacks()) {
            if (stack.getStackIndex() >= inputs.size()) continue;
            WrappedIngredient input = inputs.get(stack.getStackIndex());
            BlockEntitySpectralRelay relay = altar.getRelay(stack.getRealPosition());
            if (relay != null && input.getIngredient().test(relay.getHeldItem())) continue;

            BlockPos offset = stack.getRealPosition().subtract(altar.getBlockPos());
            poseStack.pushPose();
            poseStack.translate(offset.getX() + 0.5, offset.getY() + 0.45 + Mth.sin(time / 10F) * 0.1F,
                    offset.getZ() + 0.5);
            poseStack.mulPose(Axis.YP.rotation(time / 20F));
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    input.getRandomMatchingStack(altar.getTicksExisted()), ItemDisplayContext.GROUND,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                    new TranslucentBufferSource(bufferSource, GHOST_ALPHA), altar.getLevel(), 0);
            poseStack.popPose();
        }
    }

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
