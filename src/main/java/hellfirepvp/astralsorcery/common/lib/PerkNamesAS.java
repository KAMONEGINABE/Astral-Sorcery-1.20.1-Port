package hellfirepvp.astralsorcery.common.lib;

public class PerkNamesAS {
    public static final String NAME_INC_ALL_RES = PerkNamesAS.name("generic.inc.allres");
    public static final String NAME_INC_DODGE = PerkNamesAS.name("generic.inc.dodge");
    public static final String NAME_INC_REACH = PerkNamesAS.name("generic.inc.reach");
    public static final String NAME_INC_ARMOR = PerkNamesAS.name("generic.inc.armor");
    public static final String NAME_INC_ARMOR_TOUGHNESS = PerkNamesAS.name("generic.inc.armor_toughness");
    public static final String NAME_INC_LIFE = PerkNamesAS.name("generic.inc.life");
    public static final String NAME_INC_LIFE_RECOVERY = PerkNamesAS.name("generic.inc.life_recovery");
    public static final String NAME_INC_LIFE_LEECH = PerkNamesAS.name("generic.inc.life_leech");
    public static final String NAME_INC_PROJ_SPEED = PerkNamesAS.name("generic.inc.proj_speed");
    public static final String NAME_INC_PROJ_DAMAGE = PerkNamesAS.name("generic.inc.damage_proj");
    public static final String NAME_INC_ATTACK_SPEED = PerkNamesAS.name("generic.inc.attack_speed");
    public static final String NAME_INC_MELEE_DAMAGE = PerkNamesAS.name("generic.inc.damage_melee");
    public static final String NAME_INC_MINING_SPEED = PerkNamesAS.name("generic.inc.mining_speed");
    public static final String NAME_INC_MINING_SIZE = PerkNamesAS.name("generic.inc.mining_size");
    public static final String NAME_INC_CRIT_CHANCE = PerkNamesAS.name("generic.inc.crit_chance");
    public static final String NAME_INC_CRIT_MULTIPLIER = PerkNamesAS.name("generic.inc.crit_multiplier");
    public static final String NAME_INC_MOVESPEED = PerkNamesAS.name("generic.inc.move_speed");
    public static final String NAME_INC_SWIMSPEED = PerkNamesAS.name("generic.inc.swim_speed");
    public static final String NAME_INC_PERK_EFFECT = PerkNamesAS.name("generic.inc.perk_effect");
    public static final String NAME_INC_PERK_EXP = PerkNamesAS.name("generic.inc.perk_exp");
    public static final String NAME_INC_POTION_DURATION = PerkNamesAS.name("generic.inc.potion_duration");
    public static final String NAME_INC_CHARGE_MAX = PerkNamesAS.name("generic.inc.starlight_charge_max");
    public static final String NAME_INC_CHARGE_REGEN = PerkNamesAS.name("generic.inc.starlight_charge_regen");
    public static final String NAME_INC_THORNS = PerkNamesAS.name("generic.inc.thorns");
    public static final String NAME_INC_BLEED_DURATION = PerkNamesAS.name("generic.inc.bleed_duration");
    public static final String NAME_INC_BLEED_CHANCE = PerkNamesAS.name("generic.inc.bleed_chance");
    public static final String NAME_INC_BLEED_STACKS = PerkNamesAS.name("generic.inc.bleed_stacks");
    public static final String NAME_INC_RAMPAGE_DURATION = PerkNamesAS.name("generic.inc.rampage_duration");
    public static final String NAME_INC_ENCH_EFFECT = PerkNamesAS.name("generic.inc.ench_effect");
    public static final String NAME_INC_COOLDOWN_RECOVERY = PerkNamesAS.name("generic.inc.cooldown_reduction");
    public static final String NAME_INC_LUCK = PerkNamesAS.name("generic.inc.luck");
    public static final String NAME_ADD_ALL_RES = PerkNamesAS.name("generic.add.allres");
    public static final String NAME_ADD_DODGE = PerkNamesAS.name("generic.add.dodge");
    public static final String NAME_ADD_REACH = PerkNamesAS.name("generic.add.reach");
    public static final String NAME_ADD_ARMOR = PerkNamesAS.name("generic.add.armor");
    public static final String NAME_ADD_ARMOR_TOUGHNESS = PerkNamesAS.name("generic.add.armor_toughness");
    public static final String NAME_ADD_LIFE = PerkNamesAS.name("generic.add.life");
    public static final String NAME_ADD_LIFE_RECOVERY = PerkNamesAS.name("generic.add.life_recovery");
    public static final String NAME_ADD_LIFE_LEECH = PerkNamesAS.name("generic.add.life_leech");
    public static final String NAME_ADD_PROJ_SPEED = PerkNamesAS.name("generic.add.proj_speed");
    public static final String NAME_ADD_PROJ_DAMAGE = PerkNamesAS.name("generic.add.damage_proj");
    public static final String NAME_ADD_ATTACK_SPEED = PerkNamesAS.name("generic.add.attack_speed");
    public static final String NAME_ADD_MELEE_DAMAGE = PerkNamesAS.name("generic.add.damage_melee");
    public static final String NAME_ADD_MINING_SPEED = PerkNamesAS.name("generic.add.mining_speed");
    public static final String NAME_ADD_MINING_SIZE = PerkNamesAS.name("generic.add.mining_size");
    public static final String NAME_ADD_CRIT_CHANCE = PerkNamesAS.name("generic.add.crit_chance");
    public static final String NAME_ADD_CRIT_MULTIPLIER = PerkNamesAS.name("generic.add.crit_multiplier");
    public static final String NAME_ADD_MOVESPEED = PerkNamesAS.name("generic.add.move_speed");
    public static final String NAME_ADD_SWIMSPEED = PerkNamesAS.name("generic.add.swim_speed");
    public static final String NAME_ADD_PERK_EFFECT = PerkNamesAS.name("generic.add.perk_effect");
    public static final String NAME_ADD_PERK_EXP = PerkNamesAS.name("generic.add.perk_exp");
    public static final String NAME_ADD_POTION_DURATION = PerkNamesAS.name("generic.add.potion_duration");
    public static final String NAME_ADD_CHARGE_MAX = PerkNamesAS.name("generic.add.starlight_charge_max");
    public static final String NAME_ADD_CHARGE_REGEN = PerkNamesAS.name("generic.add.starlight_charge_regen");
    public static final String NAME_ADD_THORNS = PerkNamesAS.name("generic.add.thorns");
    public static final String NAME_ADD_BLEED_DURATION = PerkNamesAS.name("generic.add.bleed_duration");
    public static final String NAME_ADD_BLEED_CHANCE = PerkNamesAS.name("generic.add.bleed_chance");
    public static final String NAME_ADD_BLEED_STACKS = PerkNamesAS.name("generic.add.bleed_stacks");
    public static final String NAME_ADD_RAMPAGE_DURATION = PerkNamesAS.name("generic.add.rampage_duration");
    public static final String NAME_ADD_LUCK = PerkNamesAS.name("generic.add.luck");

    private PerkNamesAS() {
    }

    public static String name(String namespacedName) {
        return String.format("perk.astralsorcery.%s", namespacedName);
    }
}
