package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.lib.DamageTypesAS;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.EventFlags;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktLightning;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.util.DamageSourceUtil;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import hellfirepvp.astralsorcery.common.util.PlayerUtils;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import hellfirepvp.astralsorcery.common.util.tick.ServerScheduler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import java.util.ArrayList;
import java.util.List;

public class KeyLightningArc
extends KeyPerk {
    private static final float defaultArcChance = 0.6f;
    private static final float defaultArcPercent = 0.6f;
    private static final float defaultArcDistance = 7.0f;
    private static final int defaultArcTicks = 3;
    private static final int defaultChargeCost = 60;
    private static final int arcChains = 3;
    public static final Config CONFIG = new Config("key.lightning_arc");

    public KeyLightningArc(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.LOWEST, this::onAttack);
    }

    private void onAttack(LivingHurtEvent event) {
        if (EventFlags.LIGHTNING_ARC.isSet()) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Player player) {
            LogicalSide side = getSide(player);
            PlayerProgress prog = ResearchHelper.getProgress(player, side);
            if (side.isServer() && prog.getPerkData().hasPerkEffect(this) && prog.doPerkAbilities()) {
                float chance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT, CONFIG.arcChance.get().floatValue());
                if (rand.nextFloat() < chance && AlignmentChargeHandler.INSTANCE.drainCharge(player, side, CONFIG.chargeCost.get(), false)) {
                    float dmg = event.getAmount();
                    dmg = (float)((double)dmg * CONFIG.arcPercent.get());
                    new RepetitiveArcEffect(player.level(), player, CONFIG.arcTicks.get(), event.getEntity().getId(), dmg, CONFIG.arcDistance.get()).fire();
                }
            }
        }
    }

    static class RepetitiveArcEffect {
        private final Level world;
        private final Player player;
        private final int entityStartId;
        private final float damage;
        private final double distance;
        private int count;

        public RepetitiveArcEffect(Level world, Player player, int count, int entityStartId, float damage, double distance) {
            this.world = world;
            this.player = player;
            this.count = count;
            this.entityStartId = entityStartId;
            this.damage = damage;
            this.distance = distance;
        }

        void fire() {
            if (!this.player.isAlive()) {
                return;
            }
            int chainTimes = Math.round(PerkAttributeHelper.getOrCreateMap(this.player, LogicalSide.SERVER).modifyValue(this.player, ResearchHelper.getProgress(this.player, LogicalSide.SERVER), PerkAttributeTypesAS.ATTR_TYPE_ARC_CHAINS, 3.0f));
            List<LivingEntity> visitedEntities = new ArrayList<>();
            Entity start = this.world.getEntity(this.entityStartId);
            if (start instanceof LivingEntity startEntity && start.isAlive()) {
                AABB box = new AABB(-this.distance, -this.distance, -this.distance, this.distance, this.distance, this.distance);
                LivingEntity last = null;
                LivingEntity entity = startEntity;
                while (entity != null && entity.isAlive() && chainTimes > 0) {
                    visitedEntities.add(entity);
                    --chainTimes;
                    if (last != null) {
                        Vec3 from = entity.getBoundingBox().getCenter();
                        Vec3 to = last.getBoundingBox().getCenter();
                        ServerLevel level = (ServerLevel) this.world;
                        int color = ColorsAS.EFFECT_LIGHTNING.getRGB();
                        PacketChannel.sendToNearby(new PktLightning(from, to, color), level, entity.blockPosition(), 16);
                        PacketChannel.sendToNearby(new PktLightning(to, from, color), level, entity.blockPosition(), 16);
                    }
                    List<LivingEntity> entities = entity.level().getEntitiesOfClass(LivingEntity.class, box.move(entity.position()), LivingEntity::isAlive);
                    entities.remove(entity);
                    if (last != null) {
                        entities.remove(last);
                    }
                    entities.remove(this.player);
                    entities.removeAll(visitedEntities);
                    entities.removeIf(e -> e.getType().is(TagsAS.EntityTypes.TECHNICAL));
                    entities.removeIf(e -> !PlayerUtils.canPlayerAttackServer(this.player, e));
                    if (!entities.isEmpty()) {
                        LivingEntity tmpEntity = entity;
                        LivingEntity closest = EntityUtils.selectClosest(entities, e -> (double) e.distanceTo(tmpEntity));
                        if (closest != null && closest.isAlive()) {
                            last = entity;
                            entity = closest;
                            continue;
                        }
                        entity = null;
                        continue;
                    }
                    entity = null;
                }
                if (visitedEntities.size() > 1) {
                    visitedEntities.forEach(e -> EventFlags.LIGHTNING_ARC.executeWithFlag(() -> DamageUtil.attackEntityFrom(e, DamageSourceUtil.withEntityDirect(this.world, DamageTypesAS.STELLAR, this.player), this.damage)));
                }
            }
            if (this.count > 0) {
                --this.count;
                ServerScheduler.INSTANCE.schedule(this::fire, 12);
            }
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue arcChance;
        private ForgeConfigSpec.DoubleValue arcPercent;
        private ForgeConfigSpec.DoubleValue arcDistance;
        private ForgeConfigSpec.IntValue arcTicks;
        private ForgeConfigSpec.IntValue chargeCost;

        public Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.arcChance = cfgBuilder.comment("Sets the chance to spawn a damage-arc effect when an enemy is hit (value is in percent).").defineInRange("arcChance", (double)0.6f, 0.1, 1.0);
            this.arcPercent = cfgBuilder.comment("Defines the damage-multiplier which gets added to the damage dealt initially.").defineInRange("arcPercent", (double)0.6f, 0.1, 8.0);
            this.arcDistance = cfgBuilder.comment("Defines the distance for how far a single arc can jump/search for nearby entities.").defineInRange("arcDistance", 7.0, 0.2, 16.0);
            this.arcTicks = cfgBuilder.defineInRange("arcTicks", 3, 1, 32);
            this.chargeCost = cfgBuilder.comment("Defines the amount of starlight charge consumed per spawned lighning arc.").defineInRange("chargeCost", 60, 1, 500);
        }
    }
}
