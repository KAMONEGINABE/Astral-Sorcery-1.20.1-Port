package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.auxiliary.CropHelper;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomPositionGenerator;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Grows plants around it and has the living beings around it regenerate. Corrupted, it harvests and harms them. */
public class CEffectAevitas extends PositionListEffect<PositionListEffect.Entry> {

    private static final double GROWTH_EFFECT_RANGE = 16;

    public static final AevitasConfig CONFIG = new AevitasConfig();

    public CEffectAevitas() {
        super(ConstellationsAS.AEVITAS, CONFIG.maxAmount.get(), new BlockRandomPositionGenerator());
    }

    @Nullable
    @Override
    protected Entry createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        return CropHelper.isGrowable(level, pos) ? new Entry(pos) : null;
    }

    @Nonnull
    @Override
    protected Entry recreateElement(@Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        Entry plant = getRandomElementChanced();
        if (plant != null && level.isLoaded(plant.getPos())) {
            if (!CropHelper.isGrowable(level, plant.getPos())) {
                removeElement(plant);
            } else if (properties.isCorrupted()) {
                harvest(level, pos, plant.getPos());
            } else if (CropHelper.tryGrow(level, plant.getPos())) {
                PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.CROP_GROWTH, plant.getPos()),
                        level, plant.getPos(), GROWTH_EFFECT_RANGE);
            }
        }
        for (int i = 0; i < 2; i++) {
            findNewPosition(level, pos, properties).ifRight(at -> sendConstellationPing(level, at));
        }

        int amplifier = CONFIG.potionAmplifier.get();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getArea(pos, properties),
                LivingEntity::isAlive)) {
            if (properties.isCorrupted()) {
                apply(entity, EffectsAS.EFFECT_BLEED.get(), amplifier * 2);
                apply(entity, MobEffects.WEAKNESS, amplifier * 3);
                apply(entity, MobEffects.HUNGER, amplifier * 4);
                apply(entity, MobEffects.DIG_SLOWDOWN, amplifier * 2);
            } else {
                apply(entity, MobEffects.REGENERATION, amplifier);
            }
        }
    }

    private static void harvest(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockPos plant) {
        if (CropHelper.isHarvestable(level, plant)) {
            CropHelper.harvestAndReplant(level, plant).forEach(drop -> ItemUtils.dropItem(level,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
        } else {
            BlockUtils.breakBlockWithoutPlayer(level, plant);
        }
    }

    private static void apply(@Nonnull LivingEntity entity, @Nonnull MobEffect effect, int amplifier) {
        EntityUtils.applyPotionEffectAtHalf(entity, new MobEffectInstance(effect, 120, amplifier));
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class AevitasConfig extends CountConfig {

        public ForgeConfigSpec.IntValue potionAmplifier;

        AevitasConfig() {
            super("aevitas", 10, 4, 200);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            potionAmplifier = builder.comment("Amplifier of the potion effects this ritual provides")
                    .defineInRange("potionAmplifier", 1, 0, 10);
        }
    }
}
