package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgressManager;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Passes the knowledge of its owner on to others, as often as wanted. The owner writes what they know with a use while
 * sneaking, or with the first one.
 */
public class ItemKnowledgeShare extends ItemAS {

    private static final String TAG_KNOWLEDGE = "knowledgeTag";
    private static final String TAG_OWNER = "knowledgeOwnerUUID";
    private static final String TAG_OWNER_NAME = "knowledgeOwnerName";
    private static final String TAG_CREATIVE = "creativeKnowledge";

    public ItemKnowledgeShare() {
        super(new Properties().stacksTo(1));
    }

    /** @return a scroll that teaches everything */
    @Nonnull
    public ItemStack createCreative() {
        ItemStack stack = new ItemStack(this);
        NBTHelper.getPersistentData(stack).putBoolean(TAG_CREATIVE, true);
        return stack;
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        if (isCreative(stack)) {
            tooltip.add(Component.translatable("astralsorcery.misc.knowledge.inscribed.creative")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (!tag.contains(TAG_KNOWLEDGE)) {
            tooltip.add(Component.translatable("astralsorcery.misc.knowledge.missing").withStyle(ChatFormatting.GRAY));
        } else if (tag.contains(TAG_OWNER_NAME)) {
            tooltip.add(Component.translatable("astralsorcery.misc.knowledge.inscribed", tag.getString(TAG_OWNER_NAME))
                    .withStyle(ChatFormatting.BLUE));
        }
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        useScroll(held, player);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Nonnull
    @Override
    public InteractionResult useOn(@Nonnull UseOnContext context) {
        if (context.getPlayer() != null) {
            useScroll(context.getItemInHand(), context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private static void useScroll(@Nonnull ItemStack stack, @Nonnull Player user) {
        if (!(user instanceof ServerPlayer player)) {
            return;
        }
        if (isCreative(stack)) {
            if (!(player instanceof FakePlayer)) {
                ResearchManager.forceMaximizeAll(player);
            }
            return;
        }
        boolean mayWrite = canInscribeKnowledge(stack, player);
        if (player.isShiftKeyDown() || !NBTHelper.getPersistentData(stack).contains(TAG_KNOWLEDGE)) {
            if (mayWrite) {
                inscribe(stack, player);
            }
        } else if (!mayWrite && !(player instanceof FakePlayer)) {
            PlayerProgress knowledge = new PlayerProgress();
            knowledge.readFromNBT(NBTHelper.getPersistentData(stack).getCompound(TAG_KNOWLEDGE));
            ResearchManager.mergeProgress(knowledge, player);
        }
    }

    private static void inscribe(@Nonnull ItemStack stack, @Nonnull ServerPlayer player) {
        PlayerProgress progress = PlayerProgressManager.getProgress(player);
        if (progress == null || !progress.isValid()) {
            return;
        }
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        tag.put(TAG_KNOWLEDGE, progress.writeKnowledge());
        tag.putUUID(TAG_OWNER, player.getUUID());
        tag.putString(TAG_OWNER_NAME, player.getDisplayName().getString());
    }

    private static boolean canInscribeKnowledge(@Nonnull ItemStack stack, @Nonnull Player player) {
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        return !tag.hasUUID(TAG_OWNER) || tag.getUUID(TAG_OWNER).equals(player.getUUID());
    }

    private static boolean isCreative(@Nonnull ItemStack stack) {
        return NBTHelper.getPersistentData(stack).getBoolean(TAG_CREATIVE);
    }
}
