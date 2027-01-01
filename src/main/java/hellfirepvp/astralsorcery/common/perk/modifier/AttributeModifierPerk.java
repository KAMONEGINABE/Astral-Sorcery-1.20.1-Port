package hellfirepvp.astralsorcery.common.perk.modifier;

import com.google.common.collect.Sets;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.source.AttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

public class AttributeModifierPerk
extends AttributeConverterPerk
implements AttributeModifierProvider {
    private final Set<PerkAttributeModifier> modifiers = Sets.newHashSet();

    public AttributeModifierPerk(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Nonnull
    public <V extends AttributeModifierPerk> V addModifier(float modifier, ModifierType mode, PerkAttributeType type) {
        return addModifier(type.createModifier(modifier, mode));
    }

    @Nonnull
    public <T extends PerkAttributeModifier, V extends AttributeModifierPerk> V addModifier(T modifier) {
        this.modifiers.add(modifier);
        return (V)this;
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(Player player, LogicalSide side, boolean ignoreRequirements) {
        if (!ignoreRequirements && ResearchHelper.getProgress(player, side).getPerkData().isPerkSealed(this)) {
            return Collections.emptyList();
        }
        return new ArrayList<PerkAttributeModifier>(this.modifiers);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean addLocalizedTooltip(Collection<MutableComponent> tooltip) {
        boolean addEmptyLine;
        Collection<PerkAttributeModifier> modifiers = getModifiers(Minecraft.getInstance().player, LogicalSide.CLIENT, true);
        addEmptyLine = !modifiers.isEmpty();
        if (canSeeClient()) {
            for (PerkAttributeModifier modifier : modifiers) {
                String modifierDisplay = modifier.getLocalizedDisplayString();
                if (modifierDisplay != null) {
                    tooltip.add(Component.literal(modifierDisplay));
                    continue;
                }
                addEmptyLine = false;
            }
        }
        return addEmptyLine;
    }

    @Override
    public void deserializeData(JsonObject perkData) {
        super.deserializeData(perkData);
        this.modifiers.clear();
        if (GsonHelper.isValidNode(perkData, "modifiers")) {
            JsonArray array = GsonHelper.getAsJsonArray(perkData, "modifiers");
            for (int i = 0; i < array.size(); ++i) {
                ModifierType mode;
                JsonObject serializedModifier = GsonHelper.convertToJsonObject((JsonElement)array.get(i), (String)"modifiers[%s]");
                if (serializedModifier.has("custom")) {
                    String customKey = GsonHelper.getAsString(serializedModifier, "custom");
                    PerkAttributeModifier customModifier = (PerkAttributeModifier)RegistriesAS.REGISTRY_PERK_CUSTOM_MODIFIERS.getValue(new ResourceLocation(customKey));
                    if (customModifier == null) {
                        throw new IllegalArgumentException("Unknown specified modifier: " + customKey);
                    }
                    addModifier(customModifier);
                    continue;
                }
                String typeKey = GsonHelper.getAsString(serializedModifier, "type");
                PerkAttributeType type = (PerkAttributeType)RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.getValue(new ResourceLocation(typeKey));
                if (type == null) {
                    throw new IllegalArgumentException("Unknown modifier type: " + typeKey);
                }
                String modeKey = GsonHelper.getAsString(serializedModifier, "mode");
                try {
                    mode = ModifierType.valueOf(modeKey);
                }
                catch (Exception exc) {
                    throw new IllegalArgumentException("Unknown mode: " + modeKey);
                }
                float value = GsonHelper.getAsFloat(serializedModifier, "value");
                addModifier(value, mode, type);
            }
        }
    }

    @Override
    public void serializeData(JsonObject perkData) {
        super.serializeData(perkData);
        if (!this.modifiers.isEmpty()) {
            JsonArray array = new JsonArray();
            for (PerkAttributeModifier modifier : this.modifiers) {
                if (modifier instanceof DynamicAttributeModifier) continue;
                JsonObject serializedModifier = new JsonObject();
                if (modifier.getRegistryName() != null) {
                    serializedModifier.addProperty("custom", modifier.getRegistryName().toString());
                } else {
                    serializedModifier.addProperty("type", modifier.getAttributeType().getRegistryName().toString());
                    serializedModifier.addProperty("mode", modifier.getMode().name());
                    serializedModifier.addProperty("value", (Number)Float.valueOf(modifier.getRawValue()));
                }
                array.add((JsonElement)serializedModifier);
            }
            perkData.add("modifiers", (JsonElement)array);
        }
    }
}
