/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal.overlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournal;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.perk.reader.PerkAttributeInterpreter;
import hellfirepvp.astralsorcery.common.perk.reader.PerkAttributeReader;
import hellfirepvp.astralsorcery.common.perk.reader.PerkStatistic;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import hellfirepvp.astralsorcery.common.perk.type.vanilla.VanillaPerkAttributeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lists what the player's attributes come to with all perks applied. */
@OnlyIn(Dist.CLIENT)
public class ScreenJournalOverlayPerkStatistics extends ScreenJournalOverlay {

    private static final int HEADER_WIDTH = 190;
    private static final int DEFAULT_WIDTH = 175;
    private static final int PARCHMENT_WIDTH = 275;
    private static final int PARCHMENT_HEIGHT = 344;
    private static final int NAME_WIDTH = Mth.floor(DEFAULT_WIDTH / 1.5F) + 10;
    private static final float HEADER_SCALE = 1.4F;
    private static final int TEXT_COLOR = 0xEE333333;

    private final List<PerkStatistic> statistics = new ArrayList<>();
    private int nameStrWidth = -1;

    public ScreenJournalOverlayPerkStatistics(ScreenJournal origin) {
        super(Component.translatable("screen.astralsorcery.tome.perks.stats"), origin);
    }

    @Override
    protected void init() {
        super.init();
        statistics.clear();

        LocalPlayer player = Minecraft.getInstance().player;
        PerkAttributeInterpreter interpreter = PerkAttributeInterpreter.defaultInterpreter(player);
        for (PerkAttributeType type : RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValues()) {
            if (type instanceof VanillaPerkAttributeType vanillaType) {
                vanillaType.refreshAttribute(player);
            }
        }
        for (PerkAttributeType type : RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValues()) {
            PerkStatistic statistic = type.hasTypeApplied(player, LogicalSide.CLIENT) ? interpreter.getValue(type) : null;
            if (statistic != null) {
                statistics.add(statistic);
            }
        }
        statistics.sort(Comparator.comparing(stat -> Component.translatable(stat.getUnlocPerkTypeName()).getString()));

        nameStrWidth = 6 + statistics.stream()
                .mapToInt(stat -> Math.min(font.width(Component.translatable(stat.getUnlocPerkTypeName())), NAME_WIDTH))
                .max().orElse(0);
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float pTicks) {
        super.render(graphics, mouseX, mouseY, pTicks);

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 450);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderingDrawUtils.drawTexturedRect(graphics, TexturesAS.TEX_GUI_PARCHMENT_BLANK.getKey(),
                guiLeft + guiWidth / 2 - PARCHMENT_WIDTH / 2, guiTop + guiHeight / 2 - PARCHMENT_HEIGHT / 2,
                PARCHMENT_WIDTH, PARCHMENT_HEIGHT);
        RenderSystem.disableBlend();
        drawHeader(graphics);
        drawPageText(graphics, mouseX, mouseY);
        graphics.pose().popPose();
    }

    private void drawHeader(GuiGraphics graphics) {
        List<FormattedCharSequence> lines = font.split(Component.translatable("perk.reader.astralsorcery.gui"),
                Mth.floor(HEADER_WIDTH / HEADER_SCALE));
        int step = 14;
        float top = guiTop + 15 - lines.size() * step / 2F;
        PoseStack pose = graphics.pose();
        for (int i = 0; i < lines.size(); i++) {
            pose.pushPose();
            pose.translate(width / 2F - font.width(lines.get(i)) * HEADER_SCALE / 2F, top + i * step, 0);
            pose.scale(HEADER_SCALE, HEADER_SCALE, 1F);
            graphics.drawString(font, lines.get(i), 0, 0, TEXT_COLOR, false);
            pose.popPose();
        }
    }

    private void drawPageText(GuiGraphics graphics, int mouseX, int mouseY) {
        Map<Rectangle, PerkStatistic> values = new LinkedHashMap<>();
        int x = guiLeft + guiWidth / 2 - DEFAULT_WIDTH / 2;
        int y = guiTop + 40;
        for (PerkStatistic stat : statistics) {
            graphics.drawString(font, stat.getPerkValue(), x + nameStrWidth, y, TEXT_COLOR, false);
            values.put(new Rectangle(x + nameStrWidth, y, font.width(stat.getPerkValue()), 8), stat);

            int indent = 0;
            for (FormattedCharSequence line : font.split(Component.translatable(stat.getUnlocPerkTypeName()), NAME_WIDTH)) {
                graphics.drawString(font, line, x + indent, y, TEXT_COLOR, false);
                indent = 10;
                y += 10;
            }
            if (!stat.getSuffix().isEmpty()) {
                graphics.drawString(font, stat.getSuffix(), x + 25, y, TEXT_COLOR, false);
                y += 10;
            }
        }
        values.forEach((rect, stat) -> {
            if (rect.contains(mouseX, mouseY)) {
                drawCalculationDescription(graphics, rect.x + rect.width + 2, rect.y + 15, stat);
            }
        });
    }

    private void drawCalculationDescription(GuiGraphics graphics, int x, int y, PerkStatistic stat) {
        PerkAttributeReader reader = stat.getType().getReader();
        if (reader == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        PerkAttributeMap map = PerkAttributeHelper.getOrCreateMap(player, LogicalSide.CLIENT);
        List<Component> information = new ArrayList<>();
        information.add(describe("head", reader.getDefaultValue(map, player, LogicalSide.CLIENT)));
        information.add(describe("addition",
                reader.getModifierValueForMode(map, player, LogicalSide.CLIENT, ModifierType.ADDITION) - 1D));
        information.add(describe("increase",
                reader.getModifierValueForMode(map, player, LogicalSide.CLIENT, ModifierType.ADDED_MULTIPLY)));
        information.add(describe("moreless",
                reader.getModifierValueForMode(map, player, LogicalSide.CLIENT, ModifierType.STACKING_MULTIPLY)));
        if (!stat.getSuffix().isEmpty() || !stat.getPostProcessInfo().isEmpty()) {
            information.add(Component.empty());
        }
        if (!stat.getSuffix().isEmpty()) {
            information.add(Component.literal(stat.getSuffix()));
        }
        if (!stat.getPostProcessInfo().isEmpty()) {
            information.add(Component.literal(stat.getPostProcessInfo()));
        }
        RenderingDrawUtils.drawBlueTooltip(graphics, x, y, information, false);
    }

    private static Component describe(String part, double value) {
        return Component.translatable("perk.reader.astralsorcery.description." + part,
                PerkAttributeReader.formatDecimal(value));
    }
}
