package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Animals around it drop things without being harmed. Corrupted, it kills them for more drops. */
public class CEffectBootes extends ConstellationEffect {

    private static final int MAX_ANIMALS = 25;

    public static final BootesConfig CONFIG = new BootesConfig();

    public CEffectBootes() {
        super(ConstellationsAS.BOOTES);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        List<LivingEntity> animals = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                getArea(pos, properties), entity -> entity instanceof Animal || entity instanceof Squid));
        Collections.shuffle(animals);
        for (LivingEntity animal : animals.subList(0, Math.min(MAX_ANIMALS, animals.size()))) {
            if (properties.isCorrupted()) {
                animal.invulnerableTime = 0;
                animal.addEffect(new MobEffectInstance(EffectsAS.EFFECT_DROP_MODIFIER.get(), 1000, 5));
                animal.hurt(DamageSourceAS.stellar(level), 5000);
            } else if (RAND.nextFloat() < CONFIG.herdingChance.get()) {
                dropLoot(level, animal);
                sendConstellationPing(level, animal.blockPosition());
            }
        }
    }

    private static void dropLoot(@Nonnull ServerLevel level, @Nonnull LivingEntity animal) {
        for (ItemStack loot : EntityUtils.generateLoot(animal, DamageSourceAS.stellar(level), null)) {
            for (int i = 0; i < loot.getCount(); i++) {
                if (RAND.nextFloat() < CONFIG.herdingLootChance.get()) {
                    ItemUtils.dropItemNaturally(level, animal.getX(), animal.getY(), animal.getZ(),
                            loot.copyWithCount(1));
                }
            }
        }
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class BootesConfig extends Config {

        public ForgeConfigSpec.DoubleValue herdingChance;
        public ForgeConfigSpec.DoubleValue herdingLootChance;

        BootesConfig() {
            super("bootes", 12, 4);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            herdingChance = builder.comment("Chance that an animal is considered for generating loot")
                    .defineInRange("herdingChance", 0.05, 0, 1);
            herdingLootChance = builder.comment("Chance that an item found on the loot table is actually dropped")
                    .defineInRange("herdingLootChance", 0.01, 0, 1);
        }
    }
}
