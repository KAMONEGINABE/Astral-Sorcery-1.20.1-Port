package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.structure.AreaOfInfluencePreview;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.config.ClientConfig;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.lib.CapabilitiesAS;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.base.TileAreaOfInfluence;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Resonator â€” reveals starlight sources and area of influence.
 * Upgradeable via altar: STARLIGHT (base) â†’ FLUID_FIELDS (ichosic) â†’ AREA_SIZE (domic).
 * Upgrades are stored as an int[] in NBT; shift-right-click cycles modes.
 *
 * <p>1.16 â†’ 1.20 changes: ActionResult â†’ InteractionResultHolder, World â†’ Level.</p>
 */
public class ItemResonator extends ItemAS {

    private static final String TAG_UPGRADES = "upgrades";
    private static final String TAG_SELECTED = "selected_upgrade";
    private static final int STARLIGHT_RANGE = 48;
    private static final Random RAND = new Random();

    public ItemResonator() {
        super(new Properties().stacksTo(1));
    }

    // -------------------------------------------------------------------------
    // Upgrade storage helpers
    // -------------------------------------------------------------------------

    /** Resonators upgraded before the original recipes were restored store their upgrades directly in the tag. */
    @Nonnull
    private static CompoundTag getUpgradeData(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return new CompoundTag();
        return NBTHelper.hasPersistentData(tag) ? NBTHelper.getPersistentData(tag) : tag;
    }

    @Nonnull
    private static CompoundTag getOrCreateUpgradeData(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag data = NBTHelper.getPersistentData(tag);
        if (tag.contains(TAG_UPGRADES)) {
            data.put(TAG_UPGRADES, Objects.requireNonNull(tag.get(TAG_UPGRADES)));
            data.putInt(TAG_SELECTED, tag.getInt(TAG_SELECTED));
            tag.remove(TAG_UPGRADES);
            tag.remove(TAG_SELECTED);
        }
        return data;
    }

    /** Returns true if the given upgrade is stored in the stack's NBT. */
    public static boolean hasUpgrade(@Nonnull ItemStack stack, @Nonnull ResonatorUpgrade upgrade) {
        if (upgrade == ResonatorUpgrade.STARLIGHT) return true; // always available
        return getUpgradeIds(getUpgradeData(stack)).contains(upgrade.ordinal());
    }

    /** The original recipes write a list, older versions of the port wrote an array. */
    @Nonnull
    private static List<Integer> getUpgradeIds(@Nonnull CompoundTag tag) {
        List<Integer> ids = new ArrayList<>();
        if (tag.get(TAG_UPGRADES) instanceof CollectionTag<?> stored) {
            stored.forEach(id -> ids.add(((NumericTag) id).getAsInt()));
        }
        return ids;
    }

    /** Adds the upgrade to the stack and sets it as the selected mode. */
    public static void applyUpgrade(@Nonnull ItemStack stack, @Nonnull ResonatorUpgrade upgrade) {
        CompoundTag tag = getOrCreateUpgradeData(stack);
        List<Integer> upgrades = getUpgradeIds(tag);
        if (!upgrades.contains(upgrade.ordinal())) {
            upgrades.add(upgrade.ordinal());
        }
        ListTag stored = new ListTag();
        upgrades.forEach(id -> stored.add(IntTag.valueOf(id)));
        tag.put(TAG_UPGRADES, stored);
        tag.putInt(TAG_SELECTED, upgrade.ordinal());
    }

    /** Returns the currently selected upgrade, defaulting to STARLIGHT. */
    @Nonnull
    public static ResonatorUpgrade getSelectedUpgrade(@Nonnull ItemStack stack) {
        CompoundTag tag = getUpgradeData(stack);
        if (!tag.contains(TAG_SELECTED)) return ResonatorUpgrade.STARLIGHT;
        int idx = tag.getInt(TAG_SELECTED);
        ResonatorUpgrade[] values = ResonatorUpgrade.values();
        return (idx >= 0 && idx < values.length) ? values[idx] : ResonatorUpgrade.STARLIGHT;
    }

    /** The mode that the resonator works in for the player, who may not have come far enough to use the selected one. */
    @Nonnull
    public static ResonatorUpgrade getActiveUpgrade(@Nonnull Player player, @Nonnull ItemStack stack) {
        ResonatorUpgrade selected = getSelectedUpgrade(stack);
        return canSwitchTo(player, stack, selected) ? selected : ResonatorUpgrade.STARLIGHT;
    }

    private static boolean canSwitchTo(@Nonnull Player player, @Nonnull ItemStack stack,
                                       @Nonnull ResonatorUpgrade upgrade) {
        if (upgrade == ResonatorUpgrade.STARLIGHT) return true;
        LogicalSide side = player.level().isClientSide() ? LogicalSide.CLIENT : LogicalSide.SERVER;
        return hasUpgrade(stack, upgrade) && ResearchHelper.getProgress(player, side).getTierReached()
                .isThisLaterOrEqual(upgrade.requiredTier);
    }

    /**
     * Cycles to the next upgrade that the player can use. Wraps around. Called on shift-right-click.
     * Returns true if the mode changed.
     */
    public static boolean cycleUpgrade(@Nonnull Player player, @Nonnull ItemStack stack) {
        ResonatorUpgrade current = getActiveUpgrade(player, stack);
        ResonatorUpgrade[] values = ResonatorUpgrade.values();
        for (int i = 1; i < values.length; i++) {
            ResonatorUpgrade next = values[(current.ordinal() + i) % values.length];
            if (canSwitchTo(player, stack, next)) {
                getOrCreateUpgradeData(stack).putInt(TAG_SELECTED, next.ordinal());
                return true;
            }
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Item behaviour
    // -------------------------------------------------------------------------

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player.isShiftKeyDown() && cycleUpgrade(player, stack)) {
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Nonnull
    @Override
    public String getDescriptionId(@Nonnull ItemStack stack) {
        return "item.astralsorcery.resonator." + getSelectedUpgrade(stack).appendix;
    }

    /** Shows or hides the area that a block has an effect on. */
    @Nonnull
    @Override
    public InteractionResult onItemUseFirst(@Nonnull ItemStack stack, @Nonnull UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || getActiveUpgrade(player, stack) != ResonatorUpgrade.AREA_SIZE
                || !(level.getBlockEntity(context.getClickedPos()) instanceof TileAreaOfInfluence)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            AreaOfInfluencePreview.INSTANCE.toggle(level, context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // -------------------------------------------------------------------------
    // Inventory tick â€” visualization per held upgrade
    // -------------------------------------------------------------------------

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        Player player = Minecraft.getInstance().player;
        ResonatorUpgrade selected = player == null ? getSelectedUpgrade(stack) : getActiveUpgrade(player, stack);
        for (ResonatorUpgrade upgrade : ResonatorUpgrade.values()) {
            if (hasUpgrade(stack, upgrade)) {
                tooltip.add(Component.translatable("item.astralsorcery.resonator.upgrade." + upgrade.appendix)
                        .withStyle(upgrade == selected ? ChatFormatting.GOLD : ChatFormatting.BLUE));
            }
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level,
                              @Nonnull Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || !selected && player.getOffhandItem() != stack) return;
        switch (getActiveUpgrade(player, stack)) {
            case STARLIGHT -> {
                if (level.isClientSide()) {
                    showStarlight(level, player);
                }
            }
            case FLUID_FIELDS -> {
                if (level instanceof ServerLevel serverLevel) {
                    showLiquid(serverLevel, player);
                }
            }
            default -> {}
        }
    }

    /** Shows where much starlight can be collected. */
    @OnlyIn(Dist.CLIENT)
    private static void showStarlight(@Nonnull Level level, @Nonnull Player player) {
        float night = DayTimeHelper.getCurrentDaytimeDistribution(level);
        if (night <= 1.0E-4F) return;
        int minY = ClientConfig.CONFIG.minYFosicDisplay.get();
        for (int x = player.getBlockX() - STARLIGHT_RANGE; x <= player.getBlockX() + STARLIGHT_RANGE; x++) {
            for (int z = player.getBlockZ() - STARLIGHT_RANGE; z <= player.getBlockZ() + STARLIGHT_RANGE; z++) {
                if (RAND.nextInt(6) != 0) continue;
                BlockPos pos = new BlockPos(x, Math.max(minY, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)), z);
                float noise = SkyCollectionHelper.getSkyNoiseDistributionClient(level.dimension(), pos).orElse(0F);
                float strength = (noise - 0.4F) * 1.65F;
                strength *= strength;
                if (noise < 0.4F || RAND.nextFloat() > strength || RAND.nextFloat() > strength) continue;
                EffectHelper.sparkle(onSurface(pos), ColorsAS.RESONATOR_STARFIELD, 4F, 40)
                        .setAlphaFadeInOut(night * strength);
                if (noise >= 0.8F && RAND.nextInt(3) == 0) {
                    EffectHelper.sparkle(onSurface(pos), Color.WHITE, 0.3F, 40)
                            .setGravity(-0.001F).setAlphaFadeInOut(night);
                }
            }
        }
    }

    @Nonnull
    private static Vec3 onSurface(@Nonnull BlockPos pos) {
        return Vec3.atLowerCornerOf(pos).add(RAND.nextFloat(), 0.15, RAND.nextFloat());
    }

    /** Lets the liquid below a chunk nearby show itself. */
    private static void showLiquid(@Nonnull ServerLevel level, @Nonnull Player player) {
        float night = DayTimeHelper.getCurrentDaytimeDistribution(level);
        if (night <= 1.0E-4F || RAND.nextFloat() >= night || RAND.nextInt(12) != 0) return;
        BlockPos column = player.blockPosition().offset(RAND.nextInt(59) - 29, 0, RAND.nextInt(59) - 29);
        if (!level.isLoaded(column)) return;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (pos.distSqr(player.blockPosition()) > 75 * 75) return;
        level.getChunkAt(pos).getCapability(CapabilitiesAS.CHUNK_FLUID()).ifPresent(entry -> {
            Fluid fluid = entry.drain(1, IFluidHandler.FluidAction.SIMULATE).getFluid();
            PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.LIQUID_FOUNTAIN, pos,
                    BuiltInRegistries.FLUID.getId(fluid)), level, pos, 32);
        });
    }

    // -------------------------------------------------------------------------
    // Upgrade enum
    // -------------------------------------------------------------------------

    public enum ResonatorUpgrade {
        /** Base mode: shows starlight source locations and intensity. */
        STARLIGHT("starlight", ProgressionTier.DISCOVERY),
        /** Ichosic upgrade: visualizes liquid starlight field effects. */
        FLUID_FIELDS("liquid", ProgressionTier.TRAIT_CRAFT),
        /** Domic upgrade: previews area-of-influence for multiblock machines. */
        AREA_SIZE("structure", ProgressionTier.ATTUNEMENT);

        public final String appendix;
        private final ProgressionTier requiredTier;

        ResonatorUpgrade(String appendix, ProgressionTier requiredTier) {
            this.appendix = appendix;
            this.requiredTier = requiredTier;
        }
    }
}
