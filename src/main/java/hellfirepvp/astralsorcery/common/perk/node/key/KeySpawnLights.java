package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import hellfirepvp.astralsorcery.common.tile.BlockEntityIlluminator;
import hellfirepvp.astralsorcery.common.util.world.ChunkUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

public class KeySpawnLights
extends KeyPerk
implements PlayerTickPerk {
    private static final int defaultLightSpawnRate = 15;
    private static final int defaultLightSpawnRadius = 5;
    private static final int defaultChargeCost = 60;
    public static final Config CONFIG = new Config("key.spawn_lights");

    public KeySpawnLights(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        if (side.isServer()) {
            PlayerProgress prog = ResearchHelper.getProgress(player, side);
            if (!prog.isValid() || !prog.doPerkAbilities()) {
                return;
            }
            int spawnRate = Math.max(CONFIG.lightSpawnRate.get(), 1);
            if (player.tickCount % spawnRate == 0) {
                for (int attempts = 4; attempts > 0; --attempts) {
                    int radius = CONFIG.lightSpawnRadius.get();
                    BlockPos pos = player.blockPosition().offset(rand.nextInt(radius) * (rand.nextBoolean() ? 1 : -1), rand.nextInt(radius) * (rand.nextBoolean() ? 1 : -1), rand.nextInt(radius) * (rand.nextBoolean() ? 1 : -1));
                    if (ChunkUtils.executeWithChunk(player.level(), pos, () -> {
                        if (BlockEntityIlluminator.ILLUMINATOR_CHECK.test(player.level(), pos, player.level().getBlockState(pos)) && AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), true)) {
                            if (player.level().setBlockAndUpdate(pos, BlocksAS.FLARE_LIGHT.get().defaultBlockState())) {
                                AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false);
                                return true;
                            }
                            return false;
                        }
                        return false;
                    }, false)) {
                        return;
                    }
                }
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.IntValue lightSpawnRate;
        private ForgeConfigSpec.IntValue lightSpawnRadius;
        private ForgeConfigSpec.IntValue chargeCost;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.lightSpawnRate = cfgBuilder.comment("Defines the rate in ticks a position to spawn a light in is attempted to be found near the player").defineInRange("lightSpawnRate", 15, 4, 1000);
            this.lightSpawnRadius = cfgBuilder.comment("Defines the radius around the player the perk will search for a suitable position").defineInRange("lightSpawnRadius", 5, 2, 10);
            this.chargeCost = cfgBuilder.comment("Defines the amount of starlight charge consumed per spawned light.").defineInRange("chargeCost", 60, 1, 500);
        }
    }
}
