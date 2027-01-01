/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.constellation.mantle.effect;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.entity.EntityFlare;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.util.PlayerUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Flares follow the wearer, and attack who attacks the wearer or is attacked by them. */
public class MantleEffectBootes extends MantleEffect {

    private static final String TAG_FLARES = "flareIds";
    private static final double MAX_DISTANCE = 12;
    private static final double MAX_DISTANCE_FIGHTING = 35;

    public static final BootesConfig CONFIG = new BootesConfig();

    public MantleEffectBootes() {
        super(ConstellationsAS.BOOTES);
    }

    @Override
    protected void attachEventListeners(@Nonnull IEventBus bus) {
        bus.addListener(EventPriority.LOW, this::onHurt);
        bus.addListener(EventPriority.LOW, this::onAttacked);
    }

    @Override
    protected void tickServer(@Nonnull Player player) {
        List<EntityFlare> flares = getFlares(player);
        if (flares.size() < CONFIG.maxFlareCount.get() && player.tickCount % 80 == 0 && rand.nextInt(4) == 0
                && AlignmentChargeHandler.INSTANCE.hasCharge(player, LogicalSide.SERVER,
                        CONFIG.chargeCostPerFlare.get())) {
            EntityFlare flare = EntityTypesAS.FLARE.get().create(player.level());
            if (flare != null) {
                flare.setPos(player.position());
                flare.setFollowed(player);
                if (player.level().addFreshEntity(flare)) {
                    flares.add(flare);
                    AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER,
                            CONFIG.chargeCostPerFlare.get(), false);
                }
            }
        }
        for (EntityFlare flare : flares) {
            double distance = flare.getTarget() == null ? MAX_DISTANCE : MAX_DISTANCE_FIGHTING;
            if (flare.getFollowed() != null && flare.distanceTo(player) >= distance) {
                flare.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
            }
        }
        CompoundTag data = getData(player);
        int[] ids = flares.stream().mapToInt(Entity::getId).toArray();
        if (!Arrays.equals(ids, data.getIntArray(TAG_FLARES))) {
            data.putIntArray(TAG_FLARES, ids);
        }
    }

    @Nonnull
    private static List<EntityFlare> getFlares(@Nonnull LivingEntity owner) {
        List<EntityFlare> flares = new ArrayList<>();
        for (int id : getData(owner).getIntArray(TAG_FLARES)) {
            if (owner.level().getEntity(id) instanceof EntityFlare flare && flare.isAlive()
                    && flare.getFollowed() == owner) {
                flares.add(flare);
            }
        }
        return flares;
    }

    private void onHurt(@Nonnull LivingHurtEvent event) {
        LivingEntity hurt = event.getEntity();
        if (!hurt.level().isClientSide() && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != hurt && ItemMantle.getEffect(hurt, ConstellationsAS.BOOTES) != null) {
            getFlares(hurt).forEach(flare -> flare.setTarget(attacker));
        }
    }

    private void onAttacked(@Nonnull LivingAttackEvent event) {
        LivingEntity attacked = event.getEntity();
        if (!attacked.level().isClientSide() && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != attacked && ItemMantle.getEffect(attacker, ConstellationsAS.BOOTES) != null
                && PlayerUtils.canPlayerAttackServer(attacker, attacked)) {
            getFlares(attacker).forEach(flare -> flare.setTarget(attacked));
        }
    }

    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class BootesConfig extends Config {

        public ForgeConfigSpec.IntValue maxFlareCount;
        public ForgeConfigSpec.IntValue chargeCostPerFlare;

        public BootesConfig() {
            super("bootes");
            ForgeConfigSpec.Builder b = BUILDER;
            b.push("constellation.mantle.bootes");
            maxFlareCount = b
                    .comment("Maximum number of flares that follow the wearer.")
                    .defineInRange("maxFlareCount", 3, 0, 6);
            chargeCostPerFlare = b
                    .comment("Alignment charge consumed per flare that appears.")
                    .defineInRange("chargeCostPerFlare", 400, 0, 1000);
            b.pop();
        }
    }
}
