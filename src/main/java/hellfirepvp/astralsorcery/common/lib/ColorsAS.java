package hellfirepvp.astralsorcery.common.lib;

import java.awt.Color;
import java.util.List;

/**
 * Color constants used throughout Astral Sorcery.
 * Additional colors will be added as systems are ported.
 *
 * <p>No 1.16 → 1.20 changes — pure Java Color constants.</p>
 */
public class ColorsAS {

    private ColorsAS() {}

    // Constellation tier colors (used by IConstellation.getTierRenderColor)
    public static final Color CONSTELLATION_TYPE_MAJOR = new Color(40, 67, 204);
    public static final Color CONSTELLATION_TYPE_WEAK = new Color(67, 44, 176);
    public static final Color CONSTELLATION_SINGLE_STAR = new Color(0xF0BD00);
    public static final Color CONSTELLATION_TYPE_MINOR = new Color(93, 25, 127);

    // Constellation colors (used by IConstellation.getConstellationColor)
    public static final Color CONSTELLATION_DISCIDIA = new Color(0xE01903);
    public static final Color CONSTELLATION_ARMARA = new Color(0xB7BBB8);
    public static final Color CONSTELLATION_VICIO = new Color(0x00BDAD);
    public static final Color CONSTELLATION_AEVITAS = new Color(0x2EE400);
    public static final Color CONSTELLATION_EVORSIO = new Color(0xA00100);
    public static final Color CONSTELLATION_LUCERNA = new Color(0xFFE709);
    public static final Color CONSTELLATION_MINERALIS = new Color(0xCB7D0A);
    public static final Color CONSTELLATION_HOROLOGIUM = new Color(0x7D16B4);
    public static final Color CONSTELLATION_OCTANS = new Color(0x706EFF);
    public static final Color CONSTELLATION_BOOTES = new Color(0xD41CD6);
    public static final Color CONSTELLATION_FORNAX = new Color(0xFF4E1B);
    public static final Color CONSTELLATION_PELOTRIO = new Color(0xEC006B);
    public static final Color CONSTELLATION_GELU = new Color(0x758BA8);
    public static final Color CONSTELLATION_ULTERIA = new Color(0x347463);
    public static final Color CONSTELLATION_ALCARA = new Color(0x802952);
    public static final Color CONSTELLATION_VORUX = new Color(0xA8881E);

    // General colors (populated as systems are ported)
    public static final Color RITUAL_CONSTELLATION_AEVITAS = new Color(63, 255, 63);
    public static final Color RITUAL_CONSTELLATION_ARMARA = new Color(201, 30, 0);
    public static final Color RITUAL_CONSTELLATION_ARMARA_SECONDARY = new Color(80, 0, 150);
    public static final Color RITUAL_CONSTELLATION_LUCERNA = new Color(255, 255, 127);
    public static final Color RITUAL_CONSTELLATION_VICIO = new Color(200, 200, 255);

    public static final Color CONSTELLATION_TYPE_BLANK = new Color(0x666666);
    public static final Color CONSTELLATION_STAR = new Color(0xCCCCFF);
    public static final Color CONSTELLATION_CONNECTION = new Color(0x0033CC);

    public static final Color ROCK_CRYSTAL = new Color(0xDDDDFF);

    public static final Color NOCTURNAL_POWDER_1 = Color.BLACK;
    public static final Color NOCTURNAL_POWDER_2 = new Color(5112173);
    public static final Color NOCTURNAL_POWDER_3 = new Color(791926);
    public static final Color ILLUMINATION_POWDER_1 = Color.WHITE;
    public static final Color ILLUMINATION_POWDER_2 = new Color(0xFEFF9E);
    public static final Color ILLUMINATION_POWDER_3 = new Color(16770361);
    public static final Color CELESTIAL_CRYSTAL = new Color(0x0088FF);
    public static final Color DYE_BROWN = new Color(12022025);
    public static final Color GEM_SKY = new Color(2449845);
    public static final Color GEM_DAY = new Color(14699522);
    public static final Color GEM_NIGHT = new Color(0x808080);
    public static final Color EFFECT_CRAFT_FLARE = new Color(0x5066EC);

    /** The crystals of the refraction table, one side after the other. */
    private static final Color[] REFRACTION_TABLE_COLORS = {
            new Color(0xFF0800), new Color(0xFFCC00), new Color(0x6FFF00),
            new Color(0x00FCFF), new Color(0x0028FF), new Color(0xFF00FE),
            new Color(0xF07800), new Color(0xB4F000), new Color(0x01F000),
            new Color(0x007AF0), new Color(0x3900F0), new Color(0xF0007B)
    };

    public static final Color DYE_ORANGE = new Color(0xFF8C1D);
    public static final Color DEFAULT_GENERIC_PARTICLE = new Color(60, 0, 255);
    public static final Color RESONATOR_STARFIELD = new Color(0x00063A);
    public static final Color EFFECT_BLUE_LIGHT = new Color(0x5D98D8);
    public static final Color EFFECT_BLUE_DARK = new Color(0x005ABE);

    // Mob effect colors
    public static final Color EFFECT_BLEED        = new Color(0x751200);
    public static final Color EFFECT_CHEAT_DEATH  = new Color(0xFF5711);
    public static final Color EFFECT_DROP_MODIFIER = new Color(0xFFD114);

    public static final Color PERK_CONNECTION_UNALLOCATED = new Color(0xBBBBFF);
    public static final Color PERK_CONNECTION_ALLOCATED   = new Color(0xEEEE00);
    public static final Color PERK_CONNECTION_UNLOCKABLE  = new Color(0x0071FF);
    public static final Color PERK_UNALLOCATED            = new Color(0x3333FF);
    public static final Color PERK_ALLOCATED              = new Color(0xEEEE00);
    public static final Color PERK_UNLOCKABLE             = new Color(0xC920DD);

    public static final Color STARLIGHT = new Color(0xAADDFF);

    // Mantle effect highlight colors
    public static final Color SPECTRAL_TOOL            = new Color(0x5C2EEC);
    public static final Color EFFECT_LIGHTNING         = new Color(0x0195FF);
    public static final Color MANTLE_ARMARA_STACKS     = new Color(0x706EFF);
    public static final Color MANTLE_LUCERNA_SPAWNER   = new Color(0x9C0100);
    public static final Color MANTLE_LUCERNA_INVENTORY = new Color(0x00A903);

    // Alignment charge bar overlay
    public static final Color OVERLAY_CHARGE_MISSING = new Color(0xA20900);
    public static final Color OVERLAY_CHARGE_USAGE   = new Color(0x00B903);

    /** Colors of the crystals on both sides of the refraction table. */
    public static List<Color> getRefractionTableColors() {
        return List.of(REFRACTION_TABLE_COLORS);
    }
}
