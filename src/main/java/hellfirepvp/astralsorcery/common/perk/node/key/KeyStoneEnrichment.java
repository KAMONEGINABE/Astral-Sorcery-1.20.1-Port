package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import hellfirepvp.astralsorcery.common.util.RandomOres;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

public class KeyStoneEnrichment
extends KeyPerk
implements PlayerTickPerk {
    private static final int defaultEnrichmentRadius = 3;
    private static final int defaultChanceToEnrich = 55;
    private static final int defaultChargeCost = 150;
    public static final Config CONFIG = new Config("key.stone_enrichment");

    public KeyStoneEnrichment(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        if (side.isServer()) {
            PlayerProgress prog = ResearchHelper.getProgress(player, side);
            float modChance = CONFIG.chanceToEnrich.get();
            if (rand.nextInt(Math.round(Math.max(modChance / PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT), 1.0f))) == 0 && AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), true)) {
                float radius = CONFIG.enrichmentRadius.get();
                Vector3 vec = Vector3.atEntityCenter(player).add(rand.nextFloat() * (radius *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT)) * 2.0f - radius, rand.nextFloat() * radius * 2.0f - radius, rand.nextFloat() * radius * 2.0f - radius);
                Level world = player.level();
                BlockPos pos = vec.toBlockPos();
                if (world.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
                    Block ore = RandomOres.STONE_ENRICHMENT.getRandomBlock(player.getRandom()).orElse(null);
                    if (ore != null && world.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE)) {
                        AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCost.get(), false);
                    }
                }
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.IntValue enrichmentRadius;
        private ForgeConfigSpec.IntValue chanceToEnrich;
        private ForgeConfigSpec.IntValue chargeCost;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.enrichmentRadius = cfgBuilder.comment("Defines the radius where a random position to generate a ore at is checked for").defineInRange("enrichmentRadius", 3, 1, 15);
            this.chanceToEnrich = cfgBuilder.comment("Sets the chance (Random.nextInt(chance) == 0) to try to see if a random stone next to the player should get turned into an ore; the lower the more likely").defineInRange("chanceToEnrich", 55, 2, 512);
            this.chargeCost = cfgBuilder.comment("Defines the amount of starlight charge consumed per created ore.").defineInRange("chargeCost", 150, 1, 500);
        }
    }
}
