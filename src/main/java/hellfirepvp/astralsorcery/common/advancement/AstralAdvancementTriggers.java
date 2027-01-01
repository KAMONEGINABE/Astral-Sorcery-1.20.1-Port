/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.advancement;

import net.minecraft.advancements.CriteriaTriggers;

/**
 * Custom advancement criterion triggers for Astral Sorcery progression.
 *
 * <p>Typed triggers carry predicate data (which constellation, which recipe, etc.)
 * so advancement JSONs can match specific events. Generic triggers fire with no
 * extra conditions and are used where no matching data is needed.</p>
 *
 * <p>1.16 → 1.20 changes:
 * ICriterionTrigger/ListenerCriterionTrigger → SimpleCriterionTrigger (manages
 * listeners internally); ICriterionInstance → AbstractCriterionTriggerInstance;
 * EntityPredicate.AndPredicate.ANY_AND → ContextAwarePredicate.ANY;
 * ConditionArrayParser → DeserializationContext.</p>
 */
public final class AstralAdvancementTriggers {

    private AstralAdvancementTriggers() {}

    // Typed triggers — carry predicate data for fine-grained advancement matching

    public static final AltarCraftTrigger            ALTAR_CRAFT            = new AltarCraftTrigger();
    public static final AttuneCrystalTrigger          ATTUNE_CRYSTAL         = new AttuneCrystalTrigger();
    public static final AttuneSelfTrigger             ATTUNE_SELF            = new AttuneSelfTrigger();
    public static final DiscoverConstellationTrigger  DISCOVER_CONSTELLATION = new DiscoverConstellationTrigger();
    public static final PerkLevelTrigger              PERK_LEVEL             = new PerkLevelTrigger();

    public static void init() {
        CriteriaTriggers.register(ALTAR_CRAFT);
        CriteriaTriggers.register(ATTUNE_CRYSTAL);
        CriteriaTriggers.register(ATTUNE_SELF);
        CriteriaTriggers.register(DISCOVER_CONSTELLATION);
        CriteriaTriggers.register(PERK_LEVEL);
    }
}
