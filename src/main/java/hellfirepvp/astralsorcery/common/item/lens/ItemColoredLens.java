package hellfirepvp.astralsorcery.common.item.lens;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.BlockBreakHelper;
import hellfirepvp.astralsorcery.common.auxiliary.CropHelper;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import hellfirepvp.astralsorcery.common.util.PartialEffectExecutor;
import hellfirepvp.astralsorcery.common.util.RecipeHelper;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.data.VectorUtils;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;
import java.util.Locale;

/**
 * Colored Lens — modifies the behavior of a Lens block in the starlight network.
 * Each color provides a different effect on blocks or entities in the beam path.
 *
 * <p>Beam effects are dispatched via {@link LensColor#entityInBeam} and
 * {@link LensColor#blockInBeam}, called by {@link hellfirepvp.astralsorcery.common.tile.BlockEntityLens}
 * on each server tick when starlight is flowing through the lens.</p>
 *
 * <p>1.16 -> 1.20 changes:
 * Separate ItemColoredLens* subclass hierarchy collapsed into enum constants;
 * LensColorType abstract class replaced by LensColor enum with abstract methods;
 * World -> Level, Entity.setFire -> Entity.setSecondsOnFire,
 * DamageSource.ON_FIRE -> damageSources().onFire(),
 * Entity.getMotion/setMotion -> getDeltaMovement/setDeltaMovement.</p>
 */
public class ItemColoredLens extends ItemAS {

    private final LensColor lensColor;

    public ItemColoredLens(@Nonnull LensColor lensColor) {
        super(defaultProperties().stacksTo(16));
        this.lensColor = lensColor;
    }

    @Nonnull
    public LensColor getLensColor() {
        return lensColor;
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack,
                                @Nullable Level level,
                                @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(
                "astralsorcery.tooltip.colored_lens.type",
                Component.translatable("astralsorcery.lens.color." + lensColor.getSerializedName())));
    }

    @Override
    @Nonnull
    public InteractionResult useOn(@Nonnull UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (level.isClientSide() || player == null) {
            return InteractionResult.PASS;
        }

        BlockEntityLens lens = TileUtils.getTileAt(level, ctx.getClickedPos(), BlockEntityLens.class, false);
        if (lens == null) {
            return InteractionResult.PASS;
        }

        LensColor previous = lens.setLensColor(lensColor);
        if (!player.isCreative()) {
            ctx.getItemInHand().shrink(1);
        }
        if (previous != null) {
            player.getInventory().placeItemBackInInventory(previous.createStack());
        }
        playAttachSound(level, ctx.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    /** Takes the colored lens off a sneak-clicked lens or prism, into the used hand if possible. */
    @Nonnull
    public static InteractionResult detach(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull Player player,
                                           @Nonnull InteractionHand hand, boolean keepInCreative) {
        if (level.isClientSide() || !player.isShiftKeyDown()
                || !(level.getBlockEntity(pos) instanceof BlockEntityLens lens)) {
            return InteractionResult.PASS;
        }
        LensColor color = lens.setLensColor(null);
        if (color == null) return InteractionResult.PASS;
        ItemStack stack = color.createStack();
        if (!player.isCreative() || keepInCreative) {
            if (player.getItemInHand(hand).isEmpty()) {
                player.setItemInHand(hand, stack);
            } else if (!player.getInventory().add(stack)) {
                Block.popResource(level, pos, stack);
            }
        }
        playAttachSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    /** Drops the colored lens of a broken lens or prism. */
    public static void drop(@Nonnull Level level, @Nonnull BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityLens lens && lens.getLensColor() != null) {
            Block.popResource(level, pos, lens.getLensColor().createStack());
        }
    }

    public static void playAttachSound(@Nonnull Level level, @Nonnull BlockPos pos) {
        level.playSound(null, pos, SoundsAS.BLOCK_COLOREDLENS_ATTACH.get(),
                net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.5F);
    }

    /** Whether the lens color affects blocks, entities, both, or neither. */
    public enum TargetType {
        ANY, ENTITY, BLOCK, NONE;

        public boolean doEntityInteraction() { return this == ANY || this == ENTITY; }
        public boolean doBlockInteraction()  { return this == ANY || this == BLOCK; }
    }

    /** The player takes effects of colored lenses only if the config allows it, harmful ones only with PvP. */
    private static boolean isProtected(@Nonnull Entity entity, boolean harmful) {
        if (!(entity instanceof Player)) return false;
        MinecraftServer server = entity.getServer();
        return !CommonConfig.CONFIG.coloredLensesAffectPlayers.get()
                || harmful && (server == null || !server.isPvpAllowed());
    }

    /** Effects run on the server only. */
    public enum LensColor implements StringRepresentable {

        FIRE(new Color(0xFF7F00), TargetType.ANY, 0.1F) {
            @Override
            public void entityInBeam(@Nonnull Level level, @Nonnull Vec3 origin, @Nonnull Vec3 target,
                                     @Nonnull Entity entity, @Nonnull PartialEffectExecutor executor) {
                if (entity instanceof ItemEntity item) {
                    smelt(level, item, executor);
                } else if (entity instanceof LivingEntity && !isProtected(entity, true)) {
                    entity.hurt(level.damageSources().onFire(), 0.5F);
                    entity.setSecondsOnFire(5);
                }
            }

            private void smelt(@Nonnull Level level, @Nonnull ItemEntity item, @Nonnull PartialEffectExecutor executor) {
                ItemStack stack = item.getItem();
                ItemStack result = RecipeHelper.findSmeltingResult(level, stack)
                        .map(Tuple::getA).orElse(ItemStack.EMPTY);
                if (result.isEmpty()) return;
                while (executor.canExecute()) {
                    executor.markExecution();
                    if (level.random.nextInt(10) != 0) continue;
                    ItemUtils.dropItemNaturally(level, item.getX(), item.getY(), item.getZ(), result.copy());
                    if (stack.getCount() > 1) {
                        item.setItem(stack.copyWithCount(stack.getCount() - 1));
                    } else {
                        item.discard();
                    }
                    return;
                }
            }

            @Override
            public void blockInBeam(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                                    @Nonnull PartialEffectExecutor executor) {
                ItemStack result = RecipeHelper.findSmeltingResult(level, state)
                        .map(Tuple::getA).orElse(ItemStack.EMPTY);
                if (result.isEmpty()) return;
                sendEffect(level, pos, PktPlayEffect.EffectType.MELT_BLOCK, 0);
                while (executor.canExecute()) {
                    executor.markExecution();
                    if (level.random.nextInt(6) != 0) continue;
                    BlockState resultState = ItemUtils.createBlockState(result);
                    if (resultState != null) {
                        level.setBlock(pos, resultState, Block.UPDATE_ALL);
                    } else if (level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)) {
                        ItemUtils.dropItemNaturally(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                result.copy());
                    }
                    return;
                }
            }
        },

        BREAK(new Color(0xFFDF00), TargetType.BLOCK, 0.1F) {
            @Override
            public void blockInBeam(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                                    @Nonnull PartialEffectExecutor executor) {
                if (level instanceof ServerLevel serverLevel
                        && executor.executeAll(() -> BlockBreakHelper.addProgress(serverLevel, pos, state, 0.4F))) {
                    sendEffect(level, pos, PktPlayEffect.EffectType.BEAM_BREAK, Block.getId(state));
                }
            }
        },

        GROWTH(new Color(0x00DF00), TargetType.BLOCK, 0.1F) {
            @Override
            public void blockInBeam(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                                    @Nonnull PartialEffectExecutor executor) {
                if (!(level instanceof ServerLevel serverLevel) || !CropHelper.isGrowable(level, pos)) return;
                executor.executeAll(() -> {
                    if (level.random.nextInt(18) == 0) {
                        CropHelper.tryGrow(serverLevel, pos);
                        sendEffect(level, pos, PktPlayEffect.EffectType.CROP_GROWTH, 0);
                    }
                });
            }
        },

        DAMAGE(new Color(0xDF0000), TargetType.ENTITY, 0.2F) {
            @Override
            public void entityInBeam(@Nonnull Level level, @Nonnull Vec3 origin, @Nonnull Vec3 target,
                                     @Nonnull Entity entity, @Nonnull PartialEffectExecutor executor) {
                if (entity instanceof LivingEntity && !isProtected(entity, true)) {
                    executor.executeAll(() -> entity.hurt(DamageSourceAS.stellar(level), 1.5F));
                }
            }
        },

        REGENERATION(new Color(0xFF7FBF), TargetType.ENTITY, 0.1F) {
            @Override
            public void entityInBeam(@Nonnull Level level, @Nonnull Vec3 origin, @Nonnull Vec3 target,
                                     @Nonnull Entity entity, @Nonnull PartialEffectExecutor executor) {
                if (!(entity instanceof LivingEntity living) || isProtected(entity, false)) return;
                executor.executeAll(() -> {
                    if (level.random.nextInt(8) != 0) return;
                    if (living.isInvertedHealAndHarm()) {
                        DamageUtil.shotgunAttack(living, e -> e.hurt(DamageSourceAS.stellar(level), 0.5F));
                    } else {
                        living.heal(0.5F);
                    }
                });
            }
        },

        PUSH(new Color(0x00DFFF), TargetType.ENTITY, 0.25F) {
            @Override
            public void entityInBeam(@Nonnull Level level, @Nonnull Vec3 origin, @Nonnull Vec3 target,
                                     @Nonnull Entity entity, @Nonnull PartialEffectExecutor executor) {
                if (isProtected(entity, false)) return;
                Vec3 push = target.subtract(origin).normalize().scale(0.4);
                Vec3 motion = entity.getDeltaMovement();
                entity.setDeltaMovement(VectorUtils.limitVelocityToMinecraftLimit(new Vector3(
                        Math.min(1.0, motion.x + push.x),
                        push.y + 0.04,
                        Math.min(1.0, motion.z + push.z))).toVec3());
            }
        },

        SPECTRAL(new Color(0x7F00BF), TargetType.NONE, 0.3F);

        private static final double EFFECT_RANGE = 16.0;

        @Nonnull private final Color beamColor;
        @Nonnull private final TargetType targetType;
        private final float flowMultiplier;

        LensColor(@Nonnull Color beamColor, @Nonnull TargetType targetType, float flowMultiplier) {
            this.beamColor = beamColor;
            this.targetType = targetType;
            this.flowMultiplier = flowMultiplier;
        }

        @Nonnull
        public Color getBeamColor() { return beamColor; }

        @Nonnull
        public TargetType getTargetType() { return targetType; }

        /** Part of the starlight that the effect of the lens uses up. */
        public float getFlowMultiplier() { return flowMultiplier; }

        /** Whether starlight passes through blocks with this lens. */
        public boolean ignoresBlocks() { return this == SPECTRAL; }

        /** @param executor runs effects as often as the starlight in the beam allows */
        public void entityInBeam(@Nonnull Level level, @Nonnull Vec3 origin, @Nonnull Vec3 target,
                                 @Nonnull Entity entity, @Nonnull PartialEffectExecutor executor) {}

        /** @param executor runs effects as often as the starlight in the beam allows */
        public void blockInBeam(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                                @Nonnull PartialEffectExecutor executor) {}

        private static void sendEffect(@Nonnull Level level, @Nonnull BlockPos pos,
                                       @Nonnull PktPlayEffect.EffectType type, int data) {
            if (level instanceof ServerLevel serverLevel) {
                PacketChannel.sendToNearby(new PktPlayEffect(type, pos, data), serverLevel, pos, EFFECT_RANGE);
            }
        }

        @Nonnull
        public ItemStack createStack() {
            Item item = ForgeRegistries.ITEMS.getValue(AstralSorcery.key("colored_lens_" + getSerializedName()));
            return item != null ? new ItemStack(item) : ItemStack.EMPTY;
        }

        @Nullable
        public static LensColor byName(@Nonnull String name) {
            for (LensColor color : values()) {
                if (color.getSerializedName().equals(name)) return color;
            }
            return null;
        }

        @Override
        @Nonnull
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
