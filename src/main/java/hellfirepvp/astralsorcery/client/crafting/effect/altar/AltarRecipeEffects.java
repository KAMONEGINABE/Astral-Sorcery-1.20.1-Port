package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;


import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registry of the built-in {@link AltarRecipeEffect} singletons.
 * Each effect is a stateless object (effects use no instance fields) so
 * sharing a single instance per type is safe.
 *
 * <p>Effects are assigned to recipes in the altar recipe JSON via the
 * {@code "effect"} field. The {@link hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe}
 * serializer maps the string key to the corresponding singleton here.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class AltarRecipeEffects {

    private AltarRecipeEffects() {}

    public static final EffectAltarDefaultSparkle     DEFAULT_SPARKLE        = new EffectAltarDefaultSparkle();
    public static final EffectAltarRandomSparkle      RANDOM_SPARKLE         = new EffectAltarRandomSparkle();
    public static final EffectAltarDefaultLightbeams  DEFAULT_LIGHTBEAMS     = new EffectAltarDefaultLightbeams();
    public static final EffectAltarFocusSparkle       FOCUS_SPARKLE          = new EffectAltarFocusSparkle();
    public static final EffectPillarSparkle           PILLAR_SPARKLE         = new EffectPillarSparkle();
    public static final EffectPillarLightbeams        PILLAR_LIGHTBEAMS      = new EffectPillarLightbeams();
    public static final EffectFocusDustSwirl          FOCUS_DUST_SWIRL       = new EffectFocusDustSwirl();
    public static final EffectLargeDustSwirl          LARGE_DUST_SWIRL       = new EffectLargeDustSwirl();
    public static final EffectFocusEdge               FOCUS_EDGE             = new EffectFocusEdge();
    public static final EffectGatewayEdge             GATEWAY_EDGE           = new EffectGatewayEdge();
    public static final EffectLiquidBurst             LIQUID_BURST           = new EffectLiquidBurst();
    public static final EffectLuminescenceFlare       LUMINESCENCE_FLARE     = new EffectLuminescenceFlare();
    public static final EffectVortexPlane             VORTEX_PLANE           = new EffectVortexPlane();
    public static final EffectUpgradeAltar            UPGRADE_ALTAR          = new EffectUpgradeAltar();

    public static final BuiltInEffectDiscoveryCentralBeam  DISCOVERY_BEAM         = new BuiltInEffectDiscoveryCentralBeam();
    public static final BuiltInEffectAttunementSparkle     ATTUNEMENT_SPARKLE     = new BuiltInEffectAttunementSparkle();
    public static final BuiltInEffectConstellationLines    CONSTELLATION_LINES    = new BuiltInEffectConstellationLines();
    public static final BuiltInEffectConstellationFinish   CONSTELLATION_FINISH   = new BuiltInEffectConstellationFinish();
    public static final BuiltInEffectTraitFocusCircle      TRAIT_FOCUS_CIRCLE     = new BuiltInEffectTraitFocusCircle();
    public static final BuiltInEffectTraitRelayHighlight   TRAIT_RELAY_HIGHLIGHT  = new BuiltInEffectTraitRelayHighlight();

    /** The effects by the names recipes use for them. */
    private static final Map<ResourceLocation, AltarRecipeEffect> EFFECTS = Map.ofEntries(
            Map.entry(AstralSorcery.key("altar_default_sparkle"), DEFAULT_SPARKLE),
            Map.entry(AstralSorcery.key("altar_random_sparkle"), RANDOM_SPARKLE),
            Map.entry(AstralSorcery.key("altar_default_lightbeams"), DEFAULT_LIGHTBEAMS),
            Map.entry(AstralSorcery.key("altar_focus_sparkle"), FOCUS_SPARKLE),
            Map.entry(AstralSorcery.key("pillar_sparkle"), PILLAR_SPARKLE),
            Map.entry(AstralSorcery.key("pillar_lightbeams"), PILLAR_LIGHTBEAMS),
            Map.entry(AstralSorcery.key("focus_dust_swirl"), FOCUS_DUST_SWIRL),
            Map.entry(AstralSorcery.key("large_dust_swirl"), LARGE_DUST_SWIRL),
            Map.entry(AstralSorcery.key("focus_edge"), FOCUS_EDGE),
            Map.entry(AstralSorcery.key("gateway_edge"), GATEWAY_EDGE),
            Map.entry(AstralSorcery.key("liquid_burst"), LIQUID_BURST),
            Map.entry(AstralSorcery.key("luminescence_flare"), LUMINESCENCE_FLARE),
            Map.entry(AstralSorcery.key("vortex_plane"), VORTEX_PLANE),
            Map.entry(AstralSorcery.key("upgrade_altar"), UPGRADE_ALTAR),
            Map.entry(AstralSorcery.key("built_in_effect_discovery_central_beam"), DISCOVERY_BEAM),
            Map.entry(AstralSorcery.key("built_in_effect_attunement_sparkle"), ATTUNEMENT_SPARKLE),
            Map.entry(AstralSorcery.key("built_in_effect_constellation_lines"), CONSTELLATION_LINES),
            Map.entry(AstralSorcery.key("built_in_effect_constellation_finish"), CONSTELLATION_FINISH),
            Map.entry(AstralSorcery.key("built_in_effect_trait_focus_circle"), TRAIT_FOCUS_CIRCLE),
            Map.entry(AstralSorcery.key("built_in_effect_trait_relay_highlight"), TRAIT_RELAY_HIGHLIGHT));

    /** The effects the recipe asks for, without unknown ones. */
    @Nonnull
    public static List<AltarRecipeEffect> getEffects(@Nonnull SimpleAltarRecipe recipe) {
        return recipe.getCraftingEffects().stream().map(EFFECTS::get).filter(Objects::nonNull).toList();
    }
}
