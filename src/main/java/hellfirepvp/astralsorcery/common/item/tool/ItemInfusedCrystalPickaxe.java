package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktOreScan;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentAttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import hellfirepvp.astralsorcery.common.util.block.BlockPredicates;
import hellfirepvp.astralsorcery.common.util.object.CacheReference;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.UUID;

/** Shows the ores around the player or the clicked block. */
public class ItemInfusedCrystalPickaxe extends ItemCrystalPickaxe implements EquipmentAttributeModifierProvider {

    private static final CacheReference<PerkAttributeModifier> MODIFIER = new CacheReference<>(() ->
            new DynamicAttributeModifier(UUID.fromString("ecf80c60-3da6-4952-90d0-5db5429ea44a"),
                    PerkAttributeTypesAS.ATTR_TYPE_MINING_SIZE, ModifierType.ADDITION, 1F));


    private static final int SCAN_RADIUS = 16;
    private static final int COOLDOWN_TICKS = 120;

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return scanOres(player, player.blockPosition()) ? InteractionResultHolder.success(stack)
                : super.use(level, player, hand);
    }

    @Nonnull
    @Override
    public InteractionResult useOn(@Nonnull UseOnContext context) {
        return scanOres(context.getPlayer(), context.getClickedPos()) ? InteractionResult.SUCCESS
                : super.useOn(context);
    }

    private boolean scanOres(@Nullable Player player, @Nonnull BlockPos origin) {
        if (!(player instanceof ServerPlayer serverPlayer) || player instanceof FakePlayer
                || player.getCooldowns().isOnCooldown(this)
                || !ResearchHelper.getProgress(player, LogicalSide.SERVER).doPerkAbilities()) {
            return false;
        }
        PacketChannel.sendToPlayer(new PktOreScan(BlockDiscoverer.searchForBlocksAround(player.level(), origin,
                SCAN_RADIUS, BlockPredicates.isInTag(TagsAS.Blocks.ORES))), serverPlayer);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return true;
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(ItemStack stack, Player player, LogicalSide side,
                                                          boolean ignoreRequirements) {
        return Collections.singletonList(MODIFIER.get());
    }
}
