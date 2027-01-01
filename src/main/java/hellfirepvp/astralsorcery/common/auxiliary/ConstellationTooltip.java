package hellfirepvp.astralsorcery.common.auxiliary;

import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/** Tells which constellations an item is attuned to, as far as the player knows about them. */
@OnlyIn(Dist.CLIENT)
public final class ConstellationTooltip {

    private ConstellationTooltip() {}

    /**
     * @param text          translation key that gets the name of the constellation
     * @param constellation nothing is shown without one
     * @param tier          progress the player needs to understand this
     */
    public record Line(@Nonnull String text, @Nullable IConstellation constellation, @Nonnull ProgressionTier tier) {}

    /** @param attributes what the tooltip already tells about the attributes of the crystal */
    public static void add(@Nonnull List<Component> tooltip, @Nonnull CrystalAttributes.TooltipResult attributes,
                           @Nonnull Line... lines) {
        PlayerProgress progress = ResearchHelper.getClientProgress();
        boolean missing = attributes != CrystalAttributes.TooltipResult.ADDED_ALL;
        for (Line line : lines) {
            IConstellation constellation = line.constellation();
            if (constellation == null) continue;
            if (progress.getTierReached().isThisLaterOrEqual(line.tier())
                    && progress.hasDiscovered(constellation.getRegistryName())) {
                tooltip.add(Component.translatable(line.text(),
                        constellation.getConstellationName().copy().withStyle(ChatFormatting.BLUE))
                        .withStyle(ChatFormatting.GRAY));
            } else if (!missing) {
                tooltip.add(Component.translatable("astralsorcery.progress.missing.knowledge")
                        .withStyle(ChatFormatting.GRAY));
                missing = true;
            }
        }
    }
}
