package hellfirepvp.astralsorcery.common.constellation.mantle;

import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectAevitas;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectArmara;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectBootes;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectDiscidia;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectEvorsio;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectFornax;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectHorologium;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectLucerna;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectMineralis;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectOctans;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectPelotrio;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectVicio;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Config file with the values of all mantle effects.
 */
public final class MantleConfig {

    /** Referencing the configs here makes sure that all of them are part of {@link #SPEC}. */
    public static final List<MantleEffect.Config> CONFIGS = List.of(
            MantleEffectAevitas.CONFIG,
            MantleEffectArmara.CONFIG,
            MantleEffectBootes.CONFIG,
            MantleEffectDiscidia.CONFIG,
            MantleEffectEvorsio.CONFIG,
            MantleEffectFornax.CONFIG,
            MantleEffectHorologium.CONFIG,
            MantleEffectLucerna.CONFIG,
            MantleEffectMineralis.CONFIG,
            MantleEffectOctans.CONFIG,
            MantleEffectPelotrio.CONFIG,
            MantleEffectVicio.CONFIG);

    public static final ForgeConfigSpec SPEC = MantleEffect.Config.BUILDER.build();

    private MantleConfig() {}
}
