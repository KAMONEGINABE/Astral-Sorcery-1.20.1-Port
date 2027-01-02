package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import hellfirepvp.astralsorcery.common.entity.EntityItemExplosionResistant;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Constellation Paper — a drawing of a constellation. Holding one lets the player recognise that
 * constellation in the sky; to discover it, it has to be found there.
 *
 * <p>1.16 -> 1.20 changes:
 * addInformation -> appendHoverText,
 * ITextComponent -> Component,
 * CompoundNBT -> CompoundTag,
 * ResourceLocation unchanged.</p>
 */
public class ItemConstellationPaper extends ItemAS {

    private static final String TAG_CONSTELLATION = "constellation";

    public ItemConstellationPaper() {
        super(defaultProperties().stacksTo(1));
    }

    /**
     * Set the constellation stored on this paper.
     *
     * @param stack         the item stack
     * @param constellation the constellation's registry name
     */
    public static void setConstellation(@Nonnull ItemStack stack, @Nonnull ResourceLocation constellation) {
        stack.getOrCreateTag().putString(TAG_CONSTELLATION, constellation.toString());
    }

    /**
     * Get the constellation stored on this paper, if any.
     *
     * @param stack the item stack
     * @return the constellation's registry name, or null if none is set
     */
    @Nullable
    public static ResourceLocation getConstellation(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_CONSTELLATION)) {
            return null;
        }
        String value = tag.getString(TAG_CONSTELLATION);
        return value.isEmpty() ? null : new ResourceLocation(value);
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack,
                                @Nullable Level level,
                                @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ResourceLocation constellation = getConstellation(stack);
        IConstellation cst = constellation == null ? null : ConstellationRegistry.getConstellation(constellation);
        if (cst != null && level != null && level.isClientSide() && canClientDiscover(cst)) {
            tooltip.add(cst.getConstellationName().withStyle(ChatFormatting.BLUE));
        } else {
            tooltip.add(Component.translatable("astralsorcery.misc.noinformation").withStyle(ChatFormatting.GRAY));
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static boolean canClientDiscover(@Nonnull IConstellation cst) {
        return cst.canDiscover(null, ResearchHelper.getClientProgress());
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level,
                                                  @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            ResourceLocation key = getConstellation(stack);
            if (key != null) {
                IConstellation cst = ConstellationRegistry.getConstellation(key);
                if (cst != null) {
                    openScreenClient(cst);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @OnlyIn(Dist.CLIENT)
    private static void openScreenClient(@Nonnull IConstellation cst) {
        hellfirepvp.astralsorcery.client.screen.ClientScreenHandler.openConstellationPaperScreen(cst);
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    /** Dropped papers withstand explosions and shine in the color of their constellation. */
    @Nonnull
    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        EntityItemExplosionResistant paper = new EntityItemExplosionResistant(
                EntityTypesAS.ITEM_EXPLOSION_RESISTANT.get(), level,
                location.getX(), location.getY(), location.getZ(), stack);
        paper.load(location.saveWithoutId(new CompoundTag()));
        ResourceLocation key = getConstellation(stack);
        IConstellation constellation = key == null ? null : ConstellationRegistry.getConstellation(key);
        if (constellation != null) {
            paper.applyColor(constellation.getConstellationColor());
        }
        if (location instanceof ItemEntity item) {
            paper.setReplacedEntity(item);
        }
        return paper;
    }

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level,
                               @Nonnull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide() || !(entity instanceof ServerPlayer serverPlayer)) return;

        PlayerProgress progress = PlayerProgressHelper.getProgress(serverPlayer);
        if (progress == null) return;

        ResourceLocation key = getConstellation(stack);
        if (key == null) {
            // Blank papers show a constellation that is new to the first player who holds them
            List<IConstellation> eligible = new ArrayList<>();
            for (IConstellation c : ConstellationRegistry.getAllConstellations()) {
                if (c.canDiscover(serverPlayer, progress) && !progress.hasSeen(c.getRegistryName())) {
                    eligible.add(c);
                }
            }
            if (eligible.isEmpty()) return;
            key = eligible.get(level.random.nextInt(eligible.size())).getRegistryName();
            setConstellation(stack, key);
        }

        IConstellation constellation = ConstellationRegistry.getConstellation(key);
        if (constellation != null && constellation.canDiscover(serverPlayer, progress)
                && ResearchManager.memorizeConstellation(serverPlayer, key)) {
            serverPlayer.sendSystemMessage(Component.translatable("astralsorcery.progress.constellation.seen.chat",
                    constellation.getConstellationName().withStyle(ChatFormatting.GRAY)).withStyle(ChatFormatting.BLUE));
            if (progress.getSeenConstellations().size() == 1) {
                serverPlayer.sendSystemMessage(Component.translatable("astralsorcery.progress.constellation.seen.track")
                        .withStyle(ChatFormatting.BLUE));
            }
        }
    }
}
