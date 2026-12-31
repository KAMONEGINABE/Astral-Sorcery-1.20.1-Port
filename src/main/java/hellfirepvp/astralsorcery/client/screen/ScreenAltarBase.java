package hellfirepvp.astralsorcery.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.lib.SpritesAS;
import hellfirepvp.astralsorcery.client.resource.SpriteSheetResource;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.container.ContainerAltarBase;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Screen of the altars: a bar for the stored starlight, which also shows how much the current recipe is
 * missing, and a large preview of the result once the recipe can be started.
 */
@OnlyIn(Dist.CLIENT)
public abstract class ScreenAltarBase<T extends ContainerAltarBase> extends ScreenContainerBaseAS<T> {

    /** Arbitrary but large size, so the parts of the sprite sheet are whole numbers of pixels. */
    private static final int VIRTUAL_TEXTURE_SIZE = 4096;

    private final boolean isSmall;

    protected ScreenAltarBase(@Nonnull T menu, @Nonnull Inventory playerInventory, @Nonnull Component title,
                              @Nonnull BlockAltar.AltarType type, int width, int height) {
        super(menu, playerInventory, title,
                AstralSorcery.key("textures/gui/container_altar_" + type.getSerializedName() + ".png"), width, height);
        this.isSmall = type == BlockAltar.AltarType.DISCOVERY;
    }

    @Override
    protected void renderContainerBg(@Nonnull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (isSmall) {
            renderStarlightBar(graphics, leftPos + 6, topPos + 69, 165, 10);
        } else {
            renderStarlightBar(graphics, leftPos + 11, topPos + 104, 232, 10);
        }
    }

    @Override
    protected void renderLabels(@Nonnull GuiGraphics graphics, int mouseX, int mouseY) {
        BlockEntityAltar altar = menu.getAltar();
        SimpleAltarRecipe recipe = findRecipe(false);
        if (recipe == null) {
            return;
        }
        ItemStack output = recipe.getOutputForRender(altar.getInventory());
        float scale = isSmall ? 1.7F : 2.5F;
        graphics.pose().pushPose();
        graphics.pose().translate(isSmall ? 130F : 190F, isSmall ? 20F : 35F, 0F);
        graphics.pose().scale(scale, scale, 1F);
        graphics.renderItem(output, 0, 0);
        graphics.renderItemDecorations(font, output, 0, 0);
        graphics.pose().popPose();
    }

    @Nullable
    private SimpleAltarRecipe findRecipe(boolean ignoreStarlightRequirement) {
        return menu.getAltar().findRecipe(getMinecraft().player, ignoreStarlightRequirement);
    }

    private void renderStarlightBar(@Nonnull GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);

        BlockEntityAltar altar = menu.getAltar();
        float filled = Math.min(1F, altar.getStarlightPercentage());
        int filledWidth = (int) (width * filled);
        renderBarPart(graphics, x, y, filledWidth, height, 0F, filled);

        SimpleAltarRecipe recipe = findRecipe(true);
        if (recipe != null && altar.getStoredStarlight() < recipe.getStarlightRequired()) {
            float missing = Math.min(1F - filled, (recipe.getStarlightRequired() - altar.getStoredStarlight())
                    / (float) altar.getAltarType().getStarlightCapacity());
            graphics.setColor(0.2F, 0.5F, 1F, 0.4F);
            renderBarPart(graphics, x + filledWidth, y, (int) (width * missing), height, filled, missing);
            graphics.setColor(1F, 1F, 1F, 1F);
        }
    }

    private void renderBarPart(@Nonnull GuiGraphics graphics, int x, int y, int width, int height,
                               float start, float length) {
        if (width <= 0) {
            return;
        }
        SpriteSheetResource sprite = SpritesAS.SPR_STARLIGHT_STORE;
        Tuple<Float, Float> uv = sprite.getUVOffset(menu.getAltar().getTicksExisted());
        float u = uv.getA() + sprite.getULength() * start;
        RenderSystem.enableBlend();
        graphics.blit(sprite.getResource().getKey(), x, y, width, height,
                u * VIRTUAL_TEXTURE_SIZE, uv.getB() * VIRTUAL_TEXTURE_SIZE,
                Math.max(1, (int) (sprite.getULength() * length * VIRTUAL_TEXTURE_SIZE)),
                (int) (sprite.getVLength() * VIRTUAL_TEXTURE_SIZE),
                VIRTUAL_TEXTURE_SIZE, VIRTUAL_TEXTURE_SIZE);
        RenderSystem.disableBlend();
    }
}
