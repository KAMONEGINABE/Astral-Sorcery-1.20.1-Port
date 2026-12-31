package hellfirepvp.astralsorcery.client.screen.journal.page;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInfusion;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchNode;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Journal page for a liquid infusion: the item on the infuser, the pools around it and the result.
 */
@OnlyIn(Dist.CLIENT)
public class RenderPageLiquidInfusion extends RenderPageRecipeTemplate {

    private static final String LANG = "astralsorcery.journal.recipe.infusion.";
    private static final int GRID_SIZE = 5;
    private static final int GRID_X = 28;
    private static final int GRID_Y = 76;
    private static final float GRID_STEP = 25.15F;
    private static final int POOL_SIZE = 23;

    private final LiquidInfusion recipe;
    private final FluidStack liquid;

    public RenderPageLiquidInfusion(@Nullable ResearchNode node, int nodePage, LiquidInfusion recipe) {
        super(node, nodePage);
        this.recipe = recipe;
        this.liquid = new FluidStack(recipe.getLiquidInput(), FluidType.BUCKET_VOLUME);
    }

    @Override
    public void render(GuiGraphics graphics, int ox, int oy, float partialTick, int mouseX, int mouseY) {
        clearFrameRectangles();

        renderRecipeGrid(graphics, ox, oy, TexturesAS.TEX_GUI_BOOK_GRID_INFUSION);
        TextureAtlasSprite sprite = RenderingFluidUtils.getSprite(liquid);
        Color tint = RenderingFluidUtils.getTint(liquid);
        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                if (isPool(x, y)) {
                    graphics.blit(ox + GRID_X + Mth.floor(x * GRID_STEP), oy + GRID_Y + Mth.floor(y * GRID_STEP), 0,
                            POOL_SIZE, POOL_SIZE, sprite,
                            tint.getRed() / 255F, tint.getGreen() / 255F, tint.getBlue() / 255F, 1F);
                }
            }
        }
        renderOutput(graphics, ox + 78, oy + 25, 1.4f, recipe.getOutput());

        float renderX = ox + 80;
        float renderY = oy + 128;
        renderItemAt(graphics, renderX, renderY + 15, 1.2f, new ItemStack(BlocksAS.INFUSER.get()));
        renderIngredientAt(graphics, renderX, renderY, 1.2f, 0L, recipe.getItemInput());
    }

    /** Whether there is a pool: on the edges of the grid, but not in the corners. */
    private static boolean isPool(int x, int y) {
        boolean isEdgeX = x == 0 || x == GRID_SIZE - 1;
        boolean isEdgeY = y == 0 || y == GRID_SIZE - 1;
        return isEdgeX != isEdgeY;
    }

    @Override
    public boolean propagateMouseClick(double mouseX, double mouseY) {
        return handleBookLookupClick(mouseX, mouseY);
    }

    @Override
    public void postRender(GuiGraphics graphics, int ox, int oy, float partialTick, int mouseX, int mouseY) {
        renderHoverTooltips(graphics, mouseX, mouseY, recipe.getId(), getInfo());

        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                int left = ox + GRID_X + Mth.floor(x * GRID_STEP);
                int top = oy + GRID_Y + Mth.floor(y * GRID_STEP);
                if (isPool(x, y) && mouseX >= left && mouseX < left + POOL_SIZE
                        && mouseY >= top && mouseY < top + POOL_SIZE) {
                    graphics.renderTooltip(Minecraft.getInstance().font, liquid.getDisplayName(), mouseX, mouseY);
                }
            }
        }
    }

    private List<Component> getInfo() {
        List<Component> info = new ArrayList<>();
        info.add(Component.translatable(LANG + "liquid", liquid.getDisplayName()));
        info.add(Component.translatable(LANG + "chance.format",
                Component.translatable(LANG + "chance." + getChanceName(recipe.getConsumptionChance()))));
        if (recipe.doesConsumeMultipleFluids()) {
            info.add(Component.translatable(LANG + "multiple"));
        }
        if (!recipe.acceptsChaliceInput()
                && ResearchHelper.getClientProgress().getTierReached().isThisLaterOrEqual(ProgressionTier.TRAIT_CRAFT)) {
            info.add(Component.translatable(LANG + "no_chalice"));
        }
        if (recipe.doesCopyNBTToOutputs()) {
            info.add(Component.translatable(LANG + "copy_nbt"));
        }
        info.replaceAll(line -> line.copy().withStyle(ChatFormatting.GRAY));
        return info;
    }

    private static String getChanceName(float chance) {
        if (chance <= 0.3F) return "low";
        if (chance <= 0.7F) return "average";
        return chance < 1F ? "high" : "always";
    }
}
