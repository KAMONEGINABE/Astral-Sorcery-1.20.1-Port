package hellfirepvp.astralsorcery.common.item.tool;

import net.minecraftforge.fml.LogicalSide;
import java.util.Collections;
import java.util.Collection;
import java.util.UUID;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.util.object.CacheReference;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentAttributeModifierProvider;
import hellfirepvp.astralsorcery.common.util.block.TreeDiscoverer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fells whole trees with their leaves, unless the player sneaks. */
public class ItemInfusedCrystalAxe extends ItemCrystalAxe implements EquipmentAttributeModifierProvider {

    private static final CacheReference<PerkAttributeModifier> MODIFIER = new CacheReference<>(() ->
            new DynamicAttributeModifier(UUID.fromString("85c65b91-f44c-4aba-841d-7785eae32831"),
                    PerkAttributeTypesAS.ATTR_TYPE_INC_HARVEST_SPEED, ModifierType.ADDED_MULTIPLY, 0.1F));


    private static final int COOLDOWN_TICKS = 120;
    private static final int TREE_RADIUS = 9;

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && !player.isShiftKeyDown()
                && !player.getCooldowns().isOnCooldown(this)
                && ChainMining.breakAll(serverPlayer, () -> TreeDiscoverer.findTreeAt(player.level(), pos, TREE_RADIUS))) {
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.onBlockStartBreak(stack, pos, player);
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(ItemStack stack, Player player, LogicalSide side,
                                                          boolean ignoreRequirements) {
        return Collections.singletonList(MODIFIER.get());
    }
}
