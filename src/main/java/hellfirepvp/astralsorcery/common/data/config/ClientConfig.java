/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.data.config;

import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;

/**
 * Client-only config (not synced, affects visual/audio settings only).
 * Creates {@code config/astralsorcery-client.toml}.
 *
 * <p>These settings never affect gameplay logic and are safe for
 * clients to customize without server permission.</p>
 */
public final class ClientConfig {

    public static final ClientConfig CONFIG;
    public static final ForgeConfigSpec SPEC;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        CONFIG = new ClientConfig(builder);
        SPEC = builder.build();
    }

    /** How close the camera has to be to the start of a starlight beam for it to render. */
    public final ForgeConfigSpec.DoubleValue maxEffectRenderDistance;

    public final ForgeConfigSpec.EnumValue<ParticleAmount> particleAmount;

    /** Whether to render starlight beam effects between network nodes. */
    public final ForgeConfigSpec.BooleanValue renderStarlightBeams;

    public final ForgeConfigSpec.IntValue minYFosicDisplay;

    public final ForgeConfigSpec.ConfigValue<List<? extends String>> dimensionsWithSkyRendering;

    public final ForgeConfigSpec.ConfigValue<List<? extends String>> dimensionsWithOnlyConstellationRendering;

    private ClientConfig(@Nonnull ForgeConfigSpec.Builder builder) {
        builder.push("rendering");
        maxEffectRenderDistance = builder
                .comment("Defines how close you have to be to a starlight beam in order for it to render.")
                .defineInRange("maxEffectRenderDistance", 64.0, 1.0, 512.0);
        particleAmount = builder
                .comment("Sets the amount of particles/effects. Fast graphics lower it by another step.")
                .defineEnum("particleAmount", ParticleAmount.ALL);
        renderStarlightBeams = builder
                .comment("Render starlight beam effects between linked blocks")
                .define("renderBeams", true);
        minYFosicDisplay = builder
                .comment("Defines the minimum y-level the fosic resonator will display the fosic field on.")
                .defineInRange("minYFosicDisplay", 0, -64, 320);
        dimensionsWithSkyRendering = builder
                .comment("Whitelist of dimension ID's that will have special astral sorcery sky rendering")
                .defineList("skyRenderingEnabled", List.of(Level.OVERWORLD.location().toString()),
                        String.class::isInstance);
        dimensionsWithOnlyConstellationRendering = builder
                .comment("If a dimension is listed here as well, the sky renderer will only render constellations "
                        + "on top of the existing sky.")
                .defineList("skyRenderingConstellations", List.of(), String.class::isInstance);
        builder.pop();
    }

    /** Whether the night sky of the dimension shows constellations. */
    public boolean hasConstellations(@Nonnull Level level) {
        return dimensionsWithSkyRendering.get().contains(level.dimension().location().toString());
    }

    /** Whether all of the sky of the dimension is rendered by this mod. */
    public boolean hasAstralSky(@Nonnull Level level) {
        return hasConstellations(level)
                && !dimensionsWithOnlyConstellationRendering.get().contains(level.dimension().location().toString());
    }

    public enum ParticleAmount {
        NONE(0),
        MINIMAL(10),
        LOWERED(4),
        ALL(1);

        private final int chance;

        ParticleAmount(int chance) {
            this.chance = chance;
        }

        public boolean shouldSpawn(@Nonnull Random random) {
            return chance > 0 && random.nextInt(chance) == 0;
        }

        @Nonnull
        public ParticleAmount less() {
            return values()[Math.max(ordinal() - 1, 0)];
        }
    }
}
