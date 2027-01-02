package hellfirepvp.astralsorcery.common.item.wand;

import com.google.common.collect.Iterables;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperDamageCancelling;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.item.base.AlignmentChargeConsumer;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktShootEntity;
import hellfirepvp.astralsorcery.common.util.RaytraceAssist;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import hellfirepvp.astralsorcery.common.util.data.RandomUtils;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.tick.ServerScheduler;
import hellfirepvp.astralsorcery.common.util.world.ChunkUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Blink Wand — teleports the player to a targeted block, or launches them in their
 * look direction (dash mode). Consumes alignment charge per use.
 *
 * <p>1.16 → 1.20: PlayerEntity → Player, ServerPlayerEntity → ServerPlayer,
 * setPositionAndUpdate → teleportTo, setMotion → setDeltaMovement,
 * getCooldownTracker → getCooldowns, ActionResult → InteractionResultHolder,
 * UseAction → UseAnim, getItemInUseCount → getUseItemRemainingTicks,
 * entity.getLook(1F) → entity.getLookAngle(), isElytraFlying → isFallFlying.
 * Client VFX: onUseTick spawns Vicio-purple sparkle particles while charging in LAUNCH mode.</p>
 */
public class ItemBlinkWand extends ItemAS implements AlignmentChargeConsumer {

    private static final float COST_PER_BLINK = 700F;
    private static final float COST_PER_DASH  = 850F;
    private static final Random RAND = new Random();

    public ItemBlinkWand() {
        super(defaultProperties().stacksTo(1));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        tooltip.add(getBlinkMode(stack).getDisplay().copy().withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public float getAlignmentChargeCost(Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return 0F;
        }
        if (getBlinkMode(stack) == BlinkMode.TELEPORT) {
            return COST_PER_BLINK;
        } else if (player.isUsingItem()) {
            ItemStack held = player.getUseItem();
            if (!held.isEmpty() && held.getItem() instanceof ItemBlinkWand) {
                int timeLeft = player.getUseItemRemainingTicks();
                float strength = 0.2F + Math.min(1F, Math.min(50, stack.getUseDuration() - timeLeft) / 50F) * 0.8F;
                return COST_PER_DASH * strength;
            }
        }
        return 0F;
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isCrouching()) {
            BlinkMode nextMode = getBlinkMode(held).next();
            setBlinkMode(held, nextMode);
            player.displayClientMessage(nextMode.getDisplay(), true);
        } else if (!player.getCooldowns().isOnCooldown(this)) {
            player.startUsingItem(hand);
        }
        return InteractionResultHolder.consume(held);
    }

    @Override
    public UseAnim getUseAnimation(@Nonnull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(@Nonnull ItemStack stack) {
        return 72_000;
    }

    @Override
    public void releaseUsing(@Nonnull ItemStack stack, @Nonnull Level level,
                             @Nonnull LivingEntity entity, int timeLeft) {
        if (level.isClientSide() || !(entity instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }

        BlinkMode mode = getBlinkMode(stack);
        if (mode == BlinkMode.TELEPORT) {
            Vec3 lookVec = player.getLookAngle();
            Vector3 origin = Vector3.atEntityCorner(player).addY(0.5F);
            Vector3 look = new Vector3(lookVec.x, lookVec.y, lookVec.z).normalize().multiply(40F).add(origin);
            List<BlockPos> blockLine = new ArrayList<>();
            RaytraceAssist rta = new RaytraceAssist(origin, look);
            rta.forEachBlockPos(pos -> ChunkUtils.executeWithChunk(player.level(), pos, () -> {
                if (BlockUtils.isReplaceable(player.level(), pos) && BlockUtils.isReplaceable(player.level(), pos.above())) {
                    blockLine.add(pos);
                    return true;
                }
                return false;
            }, false));

            if (!blockLine.isEmpty()) {
                BlockPos at = Iterables.getLast(blockLine);
                if (origin.distance(at) > 5) {
                    if (AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, COST_PER_BLINK, false)) {
                        player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                        if (!player.isCreative()) {
                            player.getCooldowns().addCooldown(stack.getItem(), 40);
                        }
                    }
                }
            }
        } else if (mode == BlinkMode.LAUNCH) {
            float multiplier = entity.isFallFlying() ? 0.8F : 2.4F;
            float strength = 0.2F + Math.min(1F, Math.min(50, stack.getUseDuration() - timeLeft) / 50F) * multiplier;
            if (strength > 0.3F) {
                float chargeCost = COST_PER_DASH * 0.8F;
                if (AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, chargeCost, false)) {
                    Vec3 lookVec = player.getLookAngle();
                    Vector3 motion = new Vector3(lookVec.x, lookVec.y, lookVec.z).normalize().multiply(strength * 3F);
                    if (motion.getY() > 0) {
                        motion.setY(Mth.clamp(motion.getY() + (0.2F * strength), 0.2F * strength, Float.MAX_VALUE));
                    }
                    player.setDeltaMovement(motion.getX(), motion.getY(), motion.getZ());
                    player.fallDistance = 0F;
                    if (ItemMantle.getEffect(player, ConstellationsAS.VICIO) != null) {
                        ServerScheduler.INSTANCE.schedule(player::startFallFlying, 2);
                    }
                    PacketChannel.sendToAllTracking(new PktShootEntity(player.getId(),
                            player.getDeltaMovement(), strength), player.serverLevel(), player.blockPosition());
                    if (!entity.isFallFlying()) {
                        EventHelperDamageCancelling.markInvulnerableToNextDamage(player,
                                level.damageSources().fall());
                    }
                }
            }
        }
    }

    @Override
    public void onUseTick(@Nonnull Level level, @Nonnull LivingEntity entity,
                          @Nonnull ItemStack stack, int count) {
        if (!level.isClientSide()) return;
        float perc = 0.2F + Math.min(1F, Math.min(50, stack.getUseDuration() - count) / 50F) * 0.8F;
        playUseParticles(stack, entity, perc);
    }

    @OnlyIn(Dist.CLIENT)
    private void playUseParticles(@Nonnull ItemStack stack, @Nonnull LivingEntity entity, float usagePercent) {
        if (!(entity instanceof Player player)) return;
        if (player.getCooldowns().isOnCooldown(this)) return;
        if (getBlinkMode(stack) == BlinkMode.LAUNCH) {
            playLaunchParticles(player, usagePercent);
        } else {
            playTargetParticles(player, usagePercent);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static void playLaunchParticles(@Nonnull Player player, float usagePercent) {
        Vector3 look = new Vector3(player.getLookAngle()).normalize().multiply(20);
        Vector3 pos = Vector3.atEntityCorner(player).addY(player.getEyeHeight());
        Vector3 motion = look.clone().normalize().multiply(-0.8F + RAND.nextFloat() * -0.5F);
        Vector3 perp = look.clone().perpendicular().normalize();

        for (int i = 0; i < Math.round(usagePercent * 6); i++) {
            float distance = i == 0 ? RAND.nextFloat() * 0.4F : 0.2F + RAND.nextFloat() * 0.4F;
            float speed = i == 0 ? 0.005F : 0.5F + RAND.nextFloat() * 0.5F;
            Vector3 angle = perp.clone().rotate(Math.toRadians(RAND.nextFloat() * 360F), look).normalize();
            Vector3 at = pos.clone()
                    .add(look.clone().multiply(0.7F + RAND.nextFloat() * 0.3F))
                    .add(angle.clone().multiply(distance));
            Vector3 particleMotion = motion.clone()
                    .add(angle.clone().multiply(0.1F + RAND.nextFloat() * 0.15F))
                    .multiply(speed);
            EffectHelper.sparkle(at.toVec3(), RAND.nextBoolean() ? Color.WHITE : ColorsAS.CONSTELLATION_VICIO,
                            0.3F + RAND.nextFloat() * 0.3F, 20 + RAND.nextInt(15))
                    .setAlphaController(fx -> fx.setAlpha(usagePercent * (1F - fx.getAgeProgress())))
                    .setMotion(particleMotion.getX(), particleMotion.getY(), particleMotion.getZ());
        }
    }

    /** Shows where the wand would bring the player: green at a wall, red at the end of its reach. */
    @OnlyIn(Dist.CLIENT)
    private static void playTargetParticles(@Nonnull Player player, float usagePercent) {
        Level level = player.level();
        Vector3 origin = Vector3.atEntityCorner(player).addY(0.5F);
        Vector3 target = new Vector3(player.getLookAngle()).normalize().multiply(40F).add(origin);
        List<Vector3> line = new ArrayList<>();
        boolean clearLine = new RaytraceAssist(origin, target).forEachStep(at -> {
            BlockPos pos = at.toBlockPos();
            return ChunkUtils.executeWithChunk(level, pos, () -> {
                if (BlockUtils.isReplaceable(level, pos) && BlockUtils.isReplaceable(level, pos.above())) {
                    line.add(at);
                    return true;
                }
                return false;
            }, false);
        });
        for (int i = 0; i < line.size(); i++) {
            boolean last = i == line.size() - 1;
            if (!last && RAND.nextInt(300) != 0) {
                continue;
            }
            Color color = RAND.nextInt(3) == 0 ? Color.WHITE : ColorsAS.CONSTELLATION_VICIO;
            float scale = 0.4F + RAND.nextFloat() * 0.2F;
            float speed = RAND.nextFloat() * 0.02F;
            int age = 20 + RAND.nextInt(15);
            if (last) {
                scale *= 1.5F;
                speed *= 4F;
                age = (int) (age * 0.7F);
                color = clearLine ? ColorsAS.CONSTELLATION_EVORSIO : ColorsAS.CONSTELLATION_AEVITAS;
                if (RAND.nextInt(5) == 0) {
                    color = Color.WHITE;
                }
            }
            Vector3 motion = Vector3.random().normalize().multiply(speed);
            EffectHelper.sparkle(line.get(i).toVec3(), color, scale, age)
                    .setAlphaController(fx -> fx.setAlpha(usagePercent * (1F - fx.getAgeProgress())))
                    .setMotion(motion.getX(), motion.getY(), motion.getZ());
        }
    }

    public static void setBlinkMode(@Nonnull ItemStack stack, @Nonnull BlinkMode mode) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlinkWand)) {
            return;
        }
        NBTHelper.getPersistentData(stack).putInt("blinkMode", mode.ordinal());
    }

    @Nonnull
    public static BlinkMode getBlinkMode(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlinkWand)) {
            return BlinkMode.LAUNCH;
        }
        CompoundTag nbt = NBTHelper.getPersistentData(stack);
        return RandomUtils.getEnumEntry(BlinkMode.class, nbt.getInt("blinkMode"));
    }

    public enum BlinkMode {

        LAUNCH("launch"),
        TELEPORT("teleport");

        private final String name;

        BlinkMode(String name) {
            this.name = name;
        }

        public Component getName() {
            return Component.translatable("astralsorcery.misc.blink.mode." + this.name);
        }

        public Component getDisplay() {
            return Component.translatable("astralsorcery.misc.blink.mode", this.getName());
        }

        @Nonnull
        BlinkMode next() {
            int next = (this.ordinal() + 1) % values().length;
            return RandomUtils.getEnumEntry(BlinkMode.class, next);
        }
    }
}
