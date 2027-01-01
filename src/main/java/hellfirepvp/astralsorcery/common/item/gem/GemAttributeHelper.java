/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.gem;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.DynamicModifierHelper;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Rolls which attributes a perk gem raises. */
public final class GemAttributeHelper {

    private static final Random RAND = new Random();

    private static final float CHANCE_3_MODIFIERS = 0.4F;
    private static final float CHANCE_4_MODIFIERS = 0.15F;
    private static final float INC_LOWER = 0.05F;
    private static final float INC_HIGHER = 0.08F;

    private GemAttributeHelper() {}

    /** How often each attribute comes up. */
    @Nonnull
    public static Map<PerkAttributeType, Integer> getWeights() {
        Map<PerkAttributeType, Integer> weights = new LinkedHashMap<>();
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_HEALTH, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_MOVESPEED, 8);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_ARMOR, 8);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_REACH, 4);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_ATTACK_SPEED, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_MELEE_DAMAGE, 8);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_PROJ_DAMAGE, 8);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_HARVEST_SPEED, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_CHANCE, 4);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_MULTIPLIER, 4);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_ALL_ELEMENTAL_RESIST, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_DODGE, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_LIFE_RECOVERY, 2);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_MAXIMUM, 3);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_REGENERATION, 3);
        weights.put(PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP, 1);
        return weights;
    }

    public static boolean rollGem(@Nonnull ItemStack gem) {
        return rollGem(gem, RAND);
    }

    public static boolean rollGem(@Nonnull ItemStack gem, @Nonnull Random random) {
        ItemPerkGem.GemType gemType = ItemPerkGem.getGemType(gem);
        if (gemType == null || !DynamicModifierHelper.getStaticModifiers(gem).isEmpty()) {
            return false;
        }

        Map<PerkAttributeType, Integer> available = getWeights();
        List<DynamicAttributeModifier> modifiers = new ArrayList<>();
        int rolls = getPotentialMods(random, gemType.countModifier);
        for (int i = 0; i < rolls; i++) {
            PerkAttributeType type = removeRandom(available, random);
            float scale = (float) Math.pow(random.nextFloat(), 1F / gemType.amplifierModifier);
            float value = INC_LOWER + Mth.clamp(scale, 0F, 1F) * (INC_HIGHER - INC_LOWER);
            modifiers.add(new DynamicAttributeModifier(UUID.randomUUID(), type, ModifierType.ADDED_MULTIPLY, value));
        }
        DynamicModifierHelper.addModifiers(gem, modifiers);
        return true;
    }

    private static PerkAttributeType removeRandom(Map<PerkAttributeType, Integer> weights, Random random) {
        int pick = random.nextInt(weights.values().stream().mapToInt(Integer::intValue).sum());
        PerkAttributeType picked = null;
        for (Map.Entry<PerkAttributeType, Integer> entry : weights.entrySet()) {
            picked = entry.getKey();
            pick -= entry.getValue();
            if (pick < 0) {
                break;
            }
        }
        weights.remove(picked);
        return picked;
    }

    private static int getPotentialMods(@Nonnull Random random, float countModifier) {
        int mods = 2;
        if (random.nextFloat() < CHANCE_3_MODIFIERS + countModifier) {
            mods++;
            if (random.nextFloat() < CHANCE_4_MODIFIERS + countModifier) {
                mods++;
            }
        }
        return mods;
    }
}
