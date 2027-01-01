/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.mantle.effect;

import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import net.minecraftforge.common.ForgeConfigSpec;


/**
 * Mantle effect for Lucerna (Weak — Light).
 *
 * <p>Client tick highlights nearby entities with Lucerna yellow sparkles,
 * and periodically highlights spawners (dark red) and inventory containers (green)
 * within the configured range.</p>
 */
public class MantleEffectLucerna extends MantleEffect {

    public static final LucernaConfig CONFIG = new LucernaConfig();

    public MantleEffectLucerna() {
        super(ConstellationsAS.LUCERNA);
    }

    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class LucernaConfig extends Config {

        public ForgeConfigSpec.IntValue range;
        public ForgeConfigSpec.BooleanValue findSpawners;
        public ForgeConfigSpec.BooleanValue findChests;

        public LucernaConfig() {
            super("lucerna");
            ForgeConfigSpec.Builder b = BUILDER;
            b.push("constellation.mantle.lucerna");
            range = b
                    .comment("Maximum range in blocks for entity/block highlighting.")
                    .defineInRange("range", 48, 0, 512);
            findSpawners = b
                    .comment("Whether spawners in range should be highlighted.")
                    .define("findSpawners", true);
            findChests = b
                    .comment("Whether containers in range should be highlighted.")
                    .define("findChests", true);
            b.pop();
        }
    }
}
