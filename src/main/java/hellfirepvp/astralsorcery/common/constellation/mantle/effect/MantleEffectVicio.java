/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.mantle.effect;

import hellfirepvp.astralsorcery.common.auxiliary.PlayerAffectionFlags;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectVicio;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperTemporaryFlight;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyMantleFlight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

/**
 * Mantle effect for Vicio (Major — Movement).
 *
 * <p>The mantle works as an elytra. With a perk, its wearer can fly instead, which consumes {@code chargeCost}
 * alignment charge every second.</p>
 */
public class MantleEffectVicio extends MantleEffect {

    public static final VicioConfig CONFIG = new VicioConfig();

    public MantleEffectVicio() {
        super(ConstellationsAS.VICIO);
    }

    private static boolean hasMantleFlightPerk(@Nonnull Player player) {
        LogicalSide side = player.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
        return ResearchHelper.getProgress(player, side).getPerkData()
                .hasPerkEffect(perk -> perk instanceof KeyMantleFlight);
    }

    /** The mantle is an elytra, unless a perk has it grant real flight. */
    public static boolean isUsableElytra(@Nonnull LivingEntity wearer) {
        return wearer instanceof Player player && ItemMantle.getEffect(player, ConstellationsAS.VICIO) != null
                && !hasMantleFlightPerk(player);
    }

    @Override
    protected void tickServer(@Nonnull Player player) {
        if (!hasMantleFlightPerk(player) || !AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER,
                CONFIG.chargeCost.get(), true)) {
            return;
        }
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        EventHelperTemporaryFlight.allowFlight(player);
        if (player.getAbilities().flying && !player.onGround() && player.tickCount % 20 == 0
                && !PlayerAffectionFlags.isAffected(player, CEffectVicio.AFFECTION)) {
            AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false);
        }
    }

    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class VicioConfig extends Config {

        public ForgeConfigSpec.IntValue chargeCost;

        public VicioConfig() {
            super("vicio");
            ForgeConfigSpec.Builder b = BUILDER;
            b.push("constellation.mantle.vicio");
            chargeCost = b
                    .comment("Alignment charge consumed per second of active flight.")
                    .defineInRange("chargeCost", 100, 1, 500);
            b.pop();
        }
    }
}
