package hellfirepvp.astralsorcery.common.perk;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchProgression;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

public class ProgressGatedPerk
extends AbstractPerk {
    private BiPredicate<Player, PlayerProgress> unlockFunction = (player, progress) -> true;
    private final List<IConstellation> neededConstellations = new ArrayList<IConstellation>();
    private final List<ResearchProgression> neededResearch = new ArrayList<ResearchProgression>();
    private final List<ProgressionTier> neededProgression = new ArrayList<ProgressionTier>();

    public ProgressGatedPerk(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    public void addRequireConstellation(IConstellation cst) {
        addResearchPreRequisite((player, progress) -> progress.hasConstellationDiscovered(cst));
        this.neededConstellations.add(cst);
    }

    public void addRequireProgress(ResearchProgression research) {
        addResearchPreRequisite((player, progress) -> progress.hasResearch(research));
        this.neededResearch.add(research);
    }

    public void addRequireTier(ProgressionTier tier) {
        addResearchPreRequisite((player, progress) -> progress.getTierReached().isThisLaterOrEqual(tier));
        this.neededProgression.add(tier);
    }

    public void addResearchPreRequisite(BiPredicate<Player, PlayerProgress> unlockFunction) {
        this.unlockFunction = this.unlockFunction.and(unlockFunction);
        disableTooltipCaching();
    }

    @Override
    public boolean mayUnlockPerk(PlayerProgress progress, Player player) {
        if (!canSee(player, progress)) {
            return false;
        }
        return super.mayUnlockPerk(progress, player);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean addLocalizedTooltip(Collection<MutableComponent> tooltip) {
        if (!canSeeClient()) {
            tooltip.add(Component.translatable("perk.info.astralsorcery.missing_progress").withStyle(ChatFormatting.RED));
            return false;
        }
        return super.addLocalizedTooltip(tooltip);
    }

    @OnlyIn(Dist.CLIENT)
    public final boolean canSeeClient() {
        return canSee(Minecraft.getInstance().player, LogicalSide.CLIENT);
    }

    public final boolean canSee(Player player, LogicalSide side) {
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        if (prog.isValid()) {
            return canSee(player, prog);
        }
        return false;
    }

    public final boolean canSee(Player player, PlayerProgress progress) {
        return this.unlockFunction.test(player, progress);
    }

    @Override
    public void deserializeData(JsonObject perkData) {
        String key;
        JsonElement el;
        int i;
        JsonArray array;
        super.deserializeData(perkData);
        this.neededConstellations.clear();
        this.neededResearch.clear();
        this.neededProgression.clear();
        if (GsonHelper.isValidNode(perkData, "neededConstellations")) {
            array = GsonHelper.getAsJsonArray(perkData, "neededConstellations");
            for (i = 0; i < array.size(); ++i) {
                el = array.get(i);
                key = GsonHelper.convertToString((JsonElement)el, (String)String.format("neededConstellations[%s]", i));
                IConstellation cst = ConstellationRegistry.getConstellation(new ResourceLocation(key));
                if (cst == null) {
                    throw new JsonParseException("Unknown constellation: " + key);
                }
                addRequireConstellation(cst);
            }
        }
        if (GsonHelper.isValidNode(perkData, "neededResearch")) {
            array = GsonHelper.getAsJsonArray(perkData, "neededResearch");
            for (i = 0; i < array.size(); ++i) {
                el = array.get(i);
                key = GsonHelper.convertToString((JsonElement)el, (String)String.format("neededResearch[%s]", i));
                try {
                    addRequireProgress(ResearchProgression.valueOf(key));
                    continue;
                }
                catch (Exception exc) {
                    throw new JsonParseException("Unknown research: " + key);
                }
            }
        }
        if (GsonHelper.isValidNode(perkData, "neededProgression")) {
            array = GsonHelper.getAsJsonArray(perkData, "neededProgression");
            for (i = 0; i < array.size(); ++i) {
                el = array.get(i);
                key = GsonHelper.convertToString((JsonElement)el, (String)String.format("neededProgression[%s]", i));
                try {
                    addRequireTier(ProgressionTier.valueOf(key));
                    continue;
                }
                catch (Exception exc) {
                    throw new JsonParseException("Unknown progress: " + key);
                }
            }
        }
    }

    @Override
    public void serializeData(JsonObject perkData) {
        JsonArray array;
        super.serializeData(perkData);
        if (!this.neededConstellations.isEmpty()) {
            array = new JsonArray();
            for (IConstellation cst : this.neededConstellations) {
                array.add(cst.getRegistryName().toString());
            }
            perkData.add("neededConstellations", (JsonElement)array);
        }
        if (!this.neededResearch.isEmpty()) {
            array = new JsonArray();
            for (ResearchProgression research : this.neededResearch) {
                array.add(research.name());
            }
            perkData.add("neededResearch", (JsonElement)array);
        }
        if (!this.neededProgression.isEmpty()) {
            array = new JsonArray();
            for (ProgressionTier progress : this.neededProgression) {
                array.add(progress.name());
            }
            perkData.add("neededProgression", (JsonElement)array);
        }
    }
}
