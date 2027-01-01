/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.useeffect;

import hellfirepvp.astralsorcery.client.effect.ShiftingStarEffects;
import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.item.base.PerkExperienceRevealer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Takes the player's attunement away when it is used up. The stars of a constellation attune the
 * player to that one instead and keep the experience; the perks are lost either way.
 */
public class ItemShiftingStar extends ItemAS implements PerkExperienceRevealer {

    public ItemShiftingStar() {
        super(defaultProperties().stacksTo(1));
    }

    @Nullable
    public IMajorConstellation getBaseConstellation() {
        return null;
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        IMajorConstellation cst = getBaseConstellation();
        if (cst == null) {
            return;
        }
        if (ResearchHelper.getClientProgress().hasConstellationDiscovered(cst)) {
            tooltip.add(cst.getConstellationName().withStyle(ChatFormatting.BLUE));
        } else {
            tooltip.add(Component.translatable("astralsorcery.misc.noinformation").withStyle(ChatFormatting.GRAY));
        }
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(@Nonnull ItemStack stack) {
        return getBaseConstellation() == null ? 60 : 100;
    }

    @Nonnull
    @Override
    public UseAnim getUseAnimation(@Nonnull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(@Nonnull Level level, @Nonnull LivingEntity entity, @Nonnull ItemStack stack, int count) {
        if (level.isClientSide()) {
            ShiftingStarEffects.play(entity, getBaseConstellation(), getUseDuration(stack) - count, getUseDuration(stack));
        }
    }

    @Nonnull
    @Override
    public ItemStack finishUsingItem(@Nonnull ItemStack stack, @Nonnull Level level, @Nonnull LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return stack;
        }
        IMajorConstellation cst = getBaseConstellation();
        String message;
        if (cst != null) {
            PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.SERVER);
            if (!progress.isValid() || !progress.wasOnceAttuned() || !progress.hasConstellationDiscovered(cst)) {
                return stack;
            }
            double perkExp = progress.getPerkData().getPerkExp();
            if (!ResearchManager.setAttunedConstellation(player, cst)) {
                return stack;
            }
            ResearchManager.setExp(player, Mth.lfloor(perkExp));
            message = "astralsorcery.progress.switch.attunement";
        } else {
            if (!ResearchManager.setAttunedConstellation(player, null)) {
                return stack;
            }
            message = "astralsorcery.progress.remove.attunement";
        }
        player.sendSystemMessage(Component.translatable(message).withStyle(ChatFormatting.BLUE));
        level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1F, 1F);
        return ItemStack.EMPTY;
    }
}
