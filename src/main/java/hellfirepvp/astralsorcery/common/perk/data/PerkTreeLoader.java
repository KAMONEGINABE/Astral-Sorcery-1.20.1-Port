package hellfirepvp.astralsorcery.common.perk.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.util.MapStream;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;

public class PerkTreeLoader
extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final PerkTreeLoader INSTANCE = new PerkTreeLoader();

    private PerkTreeLoader() {
        super(GSON, "perks");
    }

    protected void apply(Map<ResourceLocation, JsonElement> dataMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        Collection loadingPerkObjects = MapStream.of(dataMap).filterKey(key -> !key.getPath().startsWith("_")).filterValue(JsonElement::isJsonObject).mapValue(JsonElement::getAsJsonObject).valueStream().collect(Collectors.toList());
        PerkTree.PERK_TREE.updateOriginPerkTree(PerkTreeLoader.loadPerkTree(loadingPerkObjects));
    }

    public static PerkTreeData loadPerkTree(Collection<JsonObject> perkTreeObjects) {
        PerkTreeData newTree = new PerkTreeData();
        int count = 0;
        for (JsonObject serializedPerkData : perkTreeObjects) {
            ResourceLocation perkRegistryName = new ResourceLocation(GsonHelper.getAsString(serializedPerkData, "registry_name"));
            ResourceLocation customClass = PerkTypeHandler.DEFAULT.getKey();
            if (serializedPerkData.has("perk_class") && !PerkTypeHandler.hasCustomType(customClass = new ResourceLocation(GsonHelper.getAsString(serializedPerkData, "perk_class")))) {
                throw new JsonParseException("Unknown perk_class: " + customClass.toString());
            }
            float posX = GsonHelper.getAsFloat(serializedPerkData, "x");
            float posY = GsonHelper.getAsFloat(serializedPerkData, "y");
            Object perk = PerkTypeHandler.convert(perkRegistryName, posX, posY, customClass);
            if (serializedPerkData.has("name")) {
                String name = GsonHelper.getAsString(serializedPerkData, "name");
                ((AbstractPerk)perk).setName(name);
            }
            if (serializedPerkData.has("hiddenUnlessAllocated")) {
                ((AbstractPerk)perk).setHiddenUnlessAllocated(GsonHelper.getAsBoolean(serializedPerkData, "hiddenUnlessAllocated"));
            }
            if (serializedPerkData.has("data")) {
                JsonObject perkData = GsonHelper.getAsJsonObject(serializedPerkData, "data");
                ((AbstractPerk)perk).deserializeData(perkData);
            }
            LoadedPerkData connector = newTree.addPerk((AbstractPerk)perk, serializedPerkData);
            if (serializedPerkData.has("connection")) {
                JsonArray connectionArray = GsonHelper.getAsJsonArray(serializedPerkData, "connection");
                for (int i = 0; i < connectionArray.size(); ++i) {
                    JsonElement connection = connectionArray.get(i);
                    String connectedPerkKey = GsonHelper.convertToString((JsonElement)connection, (String)String.format("connection[%s]", i));
                    connector.addConnection(new ResourceLocation(connectedPerkKey));
                }
            }
            ++count;
        }
        AstralSorcery.log.info("Built PerkTree with {} perks!", count);
        return newTree;
    }
}
