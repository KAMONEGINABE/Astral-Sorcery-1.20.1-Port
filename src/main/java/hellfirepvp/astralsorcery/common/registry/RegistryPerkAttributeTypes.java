package hellfirepvp.astralsorcery.common.registry;

import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeLimiter;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeAllElementalResist;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeArmor;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeArmorToughness;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeArrowSpeed;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeAttackSpeed;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeBreakSpeed;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeChargeMaximum;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeCooldown;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeCritChance;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeCritMultiplier;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeDodge;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeEnchantmentEffectiveness;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeLifeLeech;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeLifeRecovery;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeLuck;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeMaxHealth;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeMaxReach;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeMeleeAttackDamage;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeMiningSize;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeMovementSpeed;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypePerkEffect;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypePotionDuration;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeProjectileAttackDamage;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeSwimSpeed;
import hellfirepvp.astralsorcery.common.perk.type.AttributeTypeThorns;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;

public class RegistryPerkAttributeTypes {
    private RegistryPerkAttributeTypes() {
    }

    public static void init() {
        PerkAttributeTypesAS.ATTR_TYPE_INC_ALL_ELEMENTAL_RESIST = RegistryPerkAttributeTypes.register(new AttributeTypeAllElementalResist());
        PerkAttributeTypesAS.ATTR_TYPE_ARMOR = RegistryPerkAttributeTypes.register(new AttributeTypeArmor());
        PerkAttributeTypesAS.ATTR_TYPE_ARMOR_TOUGHNESS = RegistryPerkAttributeTypes.register(new AttributeTypeArmorToughness());
        PerkAttributeTypesAS.ATTR_TYPE_PROJ_SPEED = RegistryPerkAttributeTypes.register(new AttributeTypeArrowSpeed());
        PerkAttributeTypesAS.ATTR_TYPE_ATTACK_SPEED = RegistryPerkAttributeTypes.register(new AttributeTypeAttackSpeed());
        PerkAttributeTypesAS.ATTR_TYPE_INC_HARVEST_SPEED = RegistryPerkAttributeTypes.register(new AttributeTypeBreakSpeed());
        PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_CHANCE = RegistryPerkAttributeTypes.register(new AttributeTypeCritChance());
        PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_MULTIPLIER = RegistryPerkAttributeTypes.register(new AttributeTypeCritMultiplier());
        PerkAttributeTypesAS.ATTR_TYPE_INC_DODGE = RegistryPerkAttributeTypes.register(new AttributeTypeDodge());
        PerkAttributeTypesAS.ATTR_TYPE_INC_ENCH_EFFECT = RegistryPerkAttributeTypes.register(new AttributeTypeEnchantmentEffectiveness());
        PerkAttributeTypesAS.ATTR_TYPE_ATTACK_LIFE_LEECH = RegistryPerkAttributeTypes.register(new AttributeTypeLifeLeech());
        PerkAttributeTypesAS.ATTR_TYPE_LIFE_RECOVERY = RegistryPerkAttributeTypes.register(new AttributeTypeLifeRecovery());
        PerkAttributeTypesAS.ATTR_TYPE_HEALTH = RegistryPerkAttributeTypes.register(new AttributeTypeMaxHealth());
        PerkAttributeTypesAS.ATTR_TYPE_REACH = RegistryPerkAttributeTypes.register(new AttributeTypeMaxReach());
        PerkAttributeTypesAS.ATTR_TYPE_MELEE_DAMAGE = RegistryPerkAttributeTypes.register(new AttributeTypeMeleeAttackDamage());
        PerkAttributeTypesAS.ATTR_TYPE_MOVESPEED = RegistryPerkAttributeTypes.register(new AttributeTypeMovementSpeed());
        PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT = RegistryPerkAttributeTypes.register(new AttributeTypePerkEffect());
        PerkAttributeTypesAS.ATTR_TYPE_POTION_DURATION = RegistryPerkAttributeTypes.register(new AttributeTypePotionDuration());
        PerkAttributeTypesAS.ATTR_TYPE_PROJ_DAMAGE = RegistryPerkAttributeTypes.register(new AttributeTypeProjectileAttackDamage());
        PerkAttributeTypesAS.ATTR_TYPE_SWIMSPEED = RegistryPerkAttributeTypes.register(new AttributeTypeSwimSpeed());
        PerkAttributeTypesAS.ATTR_TYPE_INC_THORNS = RegistryPerkAttributeTypes.register(new AttributeTypeThorns());
        PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_MAXIMUM = RegistryPerkAttributeTypes.register(new AttributeTypeChargeMaximum());
        PerkAttributeTypesAS.ATTR_TYPE_MINING_SIZE = RegistryPerkAttributeTypes.register(new AttributeTypeMiningSize());
        PerkAttributeTypesAS.ATTR_TYPE_COOLDOWN_REDUCTION = RegistryPerkAttributeTypes.register(new AttributeTypeCooldown());
        PerkAttributeTypesAS.ATTR_TYPE_LUCK = RegistryPerkAttributeTypes.register(new AttributeTypeLuck());
        PerkAttributeTypesAS.ATTR_TYPE_BLEED_DURATION = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_BLEED_DURATION, false));
        PerkAttributeTypesAS.ATTR_TYPE_BLEED_CHANCE = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_BLEED_CHANCE, false));
        PerkAttributeTypesAS.ATTR_TYPE_BLEED_STACKS = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_BLEED_STACKS, false));
        PerkAttributeTypesAS.ATTR_TYPE_RAMPAGE_DURATION = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_RAMPAGE_DURATION, false));
        PerkAttributeTypesAS.ATTR_TYPE_INC_THORNS_RANGED = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_THORNS_RANGED, false));
        PerkAttributeTypesAS.ATTR_TYPE_ARC_CHAINS = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_ARC_CHAINS, false));
        PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_REGENERATION = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_ALIGNMENT_CHARGE_REGENERATION, true));
        PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP = RegistryPerkAttributeTypes.register(PerkAttributeType.makeDefault(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_PERK_EXP, true));
        PerkAttributeLimiter.limit(PerkAttributeTypesAS.ATTR_TYPE_INC_DODGE, () -> 0.0, () -> 0.75);
        PerkAttributeLimiter.limit(PerkAttributeTypesAS.ATTR_TYPE_INC_ALL_ELEMENTAL_RESIST, () -> 0.0, () -> 0.6);
        PerkAttributeLimiter.limit(PerkAttributeTypesAS.ATTR_TYPE_ATTACK_LIFE_LEECH, () -> 0.0, () -> 0.2);
        PerkAttributeLimiter.limit(PerkAttributeTypesAS.ATTR_TYPE_COOLDOWN_REDUCTION, () -> 0.0, () -> 0.8);
    }

    private static <T extends PerkAttributeType> T register(T type) {
        RegistriesAS.REGISTRY_PERK_ATTRIBUTE_TYPES.register(type);
        return type;
    }
}
