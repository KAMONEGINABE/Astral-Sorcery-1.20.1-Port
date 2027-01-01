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
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.LogicalSide;

import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.util.collision.CustomCollisionHandler;
import hellfirepvp.astralsorcery.mixin.accessor.FloatingTicksAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Mantle effect for Aevitas (Major — Life).
 *
 * <p>Heals and feeds the wearer, who can walk on air as well.</p>
 */
public class MantleEffectAevitas extends MantleEffect {

    public static final AevitasConfig CONFIG = new AevitasConfig();

    public MantleEffectAevitas() {
        super(ConstellationsAS.AEVITAS);
    }

    @Override
    protected void tickServer(@Nonnull Player player) {
        int healChance = CONFIG.healChance.get();
        int foodChance = CONFIG.feedChance.get();

        if (healChance > 0 && rand.nextInt(healChance) == 0) {
            player.heal(CONFIG.healthPerCycle.get().floatValue());
        }
        if (foodChance > 0 && rand.nextInt(foodChance) == 0) {
            FoodData food = player.getFoodData();
            if (food.getFoodLevel() < 20 || food.getSaturationLevel() < 5F) {
                if (AlignmentChargeHandler.INSTANCE.hasCharge(player, LogicalSide.SERVER, CONFIG.chargeCostPerFood.get())) {
                    food.eat(CONFIG.foodPerCycle.get().intValue(), 0.5F);
                    AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, CONFIG.chargeCostPerFood.get(), false);
                }
            }
        }

        if (isStandingOnAir(player)) {
            if (player instanceof ServerPlayer serverPlayer
                    && serverPlayer.connection instanceof FloatingTicksAccessor connection) {
                // Otherwise servers that don't allow flight kick the player
                connection.astralsorcery$setFloatingTicks(0);
            }
            AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER,
                    CONFIG.chargeCostPerTravelTick.get().floatValue(), false);
        }
    }

    @Override
    public Config getConfig() {
        return CONFIG;
    }

    /**
     * Returns true if the player is wearing an Aevitas mantle and has enough charge to float.
     */
    public static boolean canSupportEffect(@Nonnull Player player) {
        if (ItemMantle.getEffect(player, ConstellationsAS.AEVITAS) == null) return false;
        PlayerProgress progress = PlayerProgressHelper.getProgress(player);
        LogicalSide side = player.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
        return progress != null && progress.hasDiscovered(ConstellationsAS.AEVITAS.getRegistryName())
                && AlignmentChargeHandler.INSTANCE.hasCharge(player, side,
                        CONFIG.chargeCostPerTravelTick.get().floatValue());
    }

    /**
     * Returns true if the player is currently being held up by the walkable-air effect:
     * on ground but no solid block beneath their feet.
     */
    public static boolean isStandingOnAir(@Nonnull Player player) {
        if (!player.onGround()) return false;
        BlockPos below = player.blockPosition().below();
        return player.level().getBlockState(below).isAir();
    }

    /** Someone that wears the mantle can walk on air, and gets one block lower by sneaking. */
    public static class PlayerWalkableAir implements CustomCollisionHandler {

        private static final AABB FULL_BOX = new AABB(BlockPos.ZERO);

        @Override
        public boolean shouldAddCollisionFor(@Nullable Entity entity) {
            return entity instanceof Player player && !player.getAbilities().flying && canSupportEffect(player);
        }

        @Override
        public void addCollision(@Nullable Entity entity, @Nonnull AABB testBox,
                                 @Nonnull List<AABB> additionalCollision) {
            if (!(entity instanceof Player player)) return;
            int depth = player.getPose() == Pose.CROUCHING && isStandingOnAir(player) ? 2 : 1;
            additionalCollision.add(FULL_BOX.move(player.getX(), Math.floor(player.getY()) - depth, player.getZ()));
        }
    }

    public static class AevitasConfig extends Config {

        public ForgeConfigSpec.IntValue healChance;
        public ForgeConfigSpec.IntValue feedChance;
        public ForgeConfigSpec.DoubleValue healthPerCycle;
        public ForgeConfigSpec.DoubleValue foodPerCycle;
        public ForgeConfigSpec.DoubleValue chargeCostPerTravelTick;
        public ForgeConfigSpec.IntValue chargeCostPerHeal;
        public ForgeConfigSpec.IntValue chargeCostPerFood;

        public AevitasConfig() {
            super("aevitas");
            ForgeConfigSpec.Builder b = BUILDER;
            b.push("constellation.mantle.aevitas");
            healChance = b
                    .comment("'1 in N' chance per tick to heal. 0 = disabled.")
                    .defineInRange("healChance", 80, 0, Integer.MAX_VALUE);
            feedChance = b
                    .comment("'1 in N' chance per tick to feed. 0 = disabled.")
                    .defineInRange("feedChance", 80, 0, Integer.MAX_VALUE);
            healthPerCycle = b
                    .comment("Health restored per heal cycle.")
                    .defineInRange("healthPerCycle", 0.5, 0.0, 100.0);
            foodPerCycle = b
                    .comment("Food levels restored per feed cycle.")
                    .defineInRange("foodPerCycle", 1.0, 0.0, 100.0);
            chargeCostPerTravelTick = b
                    .comment("Charge consumed per tick while floating above air.")
                    .defineInRange("chargeCostPerTravelTick", 2.5, 0.0, 100.0);
            chargeCostPerHeal = b
                    .comment("Charge consumed per heal cycle.")
                    .defineInRange("chargeCostPerHeal", 100, 0, 1000);
            chargeCostPerFood = b
                    .comment("Charge consumed per feed cycle.")
                    .defineInRange("chargeCostPerFood", 100, 0, 1000);
            b.pop();
        }
    }
}
