package hellfirepvp.astralsorcery.client.screen.journal.page;

import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.resource.AbstractRenderableTexture;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.helper.WrappedIngredient;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.data.research.ResearchNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Journal page renderer for altar crafting recipes.
 * Shows the grid texture, all input ingredients, the output item,
 * and optionally the required focus constellation.
 *
 * <p>1.16 → 1.20: MatrixStack → GuiGraphics; getFocusConstellation now returns
 * ResourceLocation; relay inputs removed (not in port's recipe model).</p>
 */
@OnlyIn(Dist.CLIENT)
public class RenderPageAltarRecipe extends RenderPageRecipeTemplate {

    private static final int RELAY_CIRCLE_TICKS = 3000;
    private static final int RELAY_CIRCLE_RADIUS = 75;

    private final SimpleAltarRecipe recipe;
    private final AbstractRenderableTexture gridTexture;

    public RenderPageAltarRecipe(@Nullable ResearchNode node, int nodePage, SimpleAltarRecipe recipe) {
        super(node, nodePage);
        this.recipe = recipe;
        this.gridTexture = gridTextureFor(recipe.getAltarType());
    }

    private static AbstractRenderableTexture gridTextureFor(BlockAltar.AltarType type) {
        return switch (type) {
            case DISCOVERY     -> TexturesAS.TEX_GUI_BOOK_GRID_T1;
            case ATTUNEMENT    -> TexturesAS.TEX_GUI_BOOK_GRID_T2;
            case CONSTELLATION -> TexturesAS.TEX_GUI_BOOK_GRID_T3;
            case RADIANCE      -> TexturesAS.TEX_GUI_BOOK_GRID_T4;
        };
    }

    @Override
    public void render(GuiGraphics graphics, int ox, int oy, float partialTick, int mouseX, int mouseY) {
        clearFrameRectangles();

        renderRecipeGrid(graphics, ox, oy, gridTexture);

        // Output item — centered above the grid
        renderOutput(graphics, ox + 78, oy + 25, 1.4f, recipe.getOutputForRender(List.of()));

        // Required focus constellation overlay
        ResourceLocation focusKey = recipe.getFocusConstellation();
        if (focusKey != null) {
            IConstellation cst = ConstellationRegistry.getConstellation(focusKey);
            if (cst != null) {
                long tick = ClientScheduler.getClientTick();
                float brightness = 0.4f + 0.1f * RenderingConstellationUtils.getTwinkleBrightness(0, (int) tick, partialTick);
                RenderingConstellationUtils.renderConstellationSmall(graphics, cst,
                        ox + 30, oy + 78, 125, 125, brightness);
            }
        }

        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            if (recipe.getAltarType().hasSlot(slot)) {
                int column = slot % SimpleAltarRecipe.GRID_SIZE;
                int row = slot / SimpleAltarRecipe.GRID_SIZE;
                renderIngredientAt(graphics, ox + 30 + column * 25F,
                        oy + 78 + row * 25F, 1.1f, slot * 20L,
                        recipe.getIngredients().get(slot));
            }
        }
        renderRelayInputs(graphics, ox + 80, oy + 128);
    }

    /** The inputs for the spectral relays slowly circle around the grid. */
    private void renderRelayInputs(GuiGraphics graphics, int centerX, int centerY) {
        List<WrappedIngredient> inputs = recipe.getRelayInputs();
        double turn = ClientScheduler.getClientTick() % RELAY_CIRCLE_TICKS / (double) RELAY_CIRCLE_TICKS;
        for (int i = 0; i < inputs.size(); i++) {
            double angle = (turn + i / (double) inputs.size()) * 2 * Math.PI + Math.PI;
            renderIngredientAt(graphics, (float) (centerX + Math.sin(angle) * RELAY_CIRCLE_RADIUS),
                    (float) (centerY + Math.cos(angle) * RELAY_CIRCLE_RADIUS), 1F, i * 20L,
                    inputs.get(i).getIngredient());
        }
    }

    @Override
    public void postRender(GuiGraphics graphics, int ox, int oy, float partialTick, int mouseX, int mouseY) {
        List<Component> info = new ArrayList<>();
        addAltarRecipeTooltip(recipe, info);
        ResourceLocation focusKey = recipe.getFocusConstellation();
        IConstellation focus = focusKey == null ? null : ConstellationRegistry.getConstellation(focusKey);
        if (focus != null) {
            info.add(Component.translatable("astralsorcery.journal.recipe.constellation",
                    focus.getConstellationName()));
        }
        renderHoverTooltips(graphics, mouseX, mouseY, recipe.getId(), info);
    }

    @Override
    public boolean propagateMouseClick(double mouseX, double mouseY) {
        return handleRecipeNameCopyClick(mouseX, mouseY, recipe) || handleBookLookupClick(mouseX, mouseY);
    }
}
