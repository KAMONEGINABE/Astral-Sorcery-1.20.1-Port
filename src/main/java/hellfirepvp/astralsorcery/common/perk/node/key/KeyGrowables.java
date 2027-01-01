package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.auxiliary.CropHelper;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

public class KeyGrowables
extends KeyPerk
implements PlayerTickPerk {
    private static final float defaultChanceToBonemeal = 0.3f;
    private static final int defaultRadius = 3;
    private static final int defaultChargeCost = 120;
    public static final Config CONFIG = new Config("key.growable");

    public KeyGrowables(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        if (!side.isServer()) {
            return;
        }
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        float cChance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT, CONFIG.chanceToBonemeal.get().floatValue());
        if (rand.nextFloat() < cChance && AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), true)) {
            float fRadius = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT, CONFIG.radius.get());
            int rRadius = Math.max(Mth.floor((float)fRadius), 1);
            BlockPos pos = player.blockPosition().offset(rand.nextInt(rRadius * 2) + 1 - rRadius, rand.nextInt(rRadius * 2) + 1 - rRadius, rand.nextInt(rRadius * 2) + 1 - rRadius);
            Level w = player.level();
            PktPlayEffect pkt = null;
            if (CropHelper.isGrowable(w, pos)) {
                if (CropHelper.tryGrow((ServerLevel) w, pos)) {
                    AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false);
                    pkt = new PktPlayEffect(PktPlayEffect.EffectType.CROP_GROWTH, pos);
                }
            } else {
                BlockState at = w.getBlockState(pos);
                if (at.getBlock().equals(Blocks.DIRT) && w.isEmptyBlock(pos.above()) && w.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState())) {
                    AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false);
                    pkt = new PktPlayEffect(PktPlayEffect.EffectType.CROP_GROWTH, pos);
                }
            }
            if (pkt != null) {
                PacketChannel.sendToNearby(pkt, (ServerLevel) w, pos, 16);
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue chanceToBonemeal;
        private ForgeConfigSpec.IntValue radius;
        private ForgeConfigSpec.IntValue chargeCost;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.chanceToBonemeal = cfgBuilder.comment("Sets the chance to try to see if a random plant near the player gets bonemeal'd.").defineInRange("chanceToBonemeal", (double)0.3f, 0.0, 1.0);
            this.radius = cfgBuilder.comment("Defines the radius around which the perk effect should apply around the player.").defineInRange("radius", 3, 1, 16);
            this.chargeCost = cfgBuilder.comment("Defines the amount of starlight charge consumed per growth-attempt.").defineInRange("chargeCost", 120, 1, 500);
        }
    }
}
