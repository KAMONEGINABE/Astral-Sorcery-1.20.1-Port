package hellfirepvp.astralsorcery.common.perk.node.socket;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.fml.LogicalSide;

public interface GemSocketItem {
    default <T extends AbstractPerk> void onInsert(ItemStack stack, T perk, Player player, PlayerProgress progress) {
    }

    default <T extends AbstractPerk> void onExtract(ItemStack stack, T perk, Player player, PlayerProgress progress) {
    }

    default <T extends AbstractPerk> boolean canBeInserted(ItemStack stack, T perk, Player player, PlayerProgress progress, LogicalSide side) {
        return true;
    }

    default <T extends AbstractPerk> List<DynamicAttributeModifier> getModifiers(ItemStack stack, T perk, Player player, LogicalSide side) {
        return new ArrayList<DynamicAttributeModifier>();
    }

    default <T extends AbstractPerk> void addTooltip(ItemStack stack, T perk, List<MutableComponent> toolTip) {
    }
}
