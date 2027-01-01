package hellfirepvp.astralsorcery.common.perk.node.socket;

import hellfirepvp.astralsorcery.common.data.research.PerkAllocationType;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.lib.PerkNamesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.node.MajorPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreeGem;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import java.util.Collection;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

public class GemSocketMajorPerk
extends MajorPerk
implements GemSocketPerk {
    public GemSocketMajorPerk(ResourceLocation name, float x, float y) {
        super(name, x, y);
        setName(PerkNamesAS.name("gem_socket"));
        disableTooltipCaching();
    }

    protected PerkTreePoint<? extends GemSocketMajorPerk> initPerkTreePoint() {
        return new PerkTreeGem<GemSocketMajorPerk>(this, getOffset());
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(Player player, LogicalSide side, boolean ignoreRequirements) {
        Collection<PerkAttributeModifier> mods = super.getModifiers(player, side, ignoreRequirements);
        ItemStack contained = getContainedItem(player, side);
        if (!contained.isEmpty() && contained.getItem() instanceof GemSocketItem) {
            mods.addAll(((GemSocketItem)contained.getItem()).getModifiers(contained, this, player, side));
        }
        return mods;
    }

    @Override
    public void onRemovePerkServer(Player player, PerkAllocationType allocationType, PlayerProgress progress, CompoundTag dataStorage) {
        super.onRemovePerkServer(player, allocationType, progress, dataStorage);
        if (progress.getPerkData().getAllocationTypes(this).size() <= 1) {
            dropItemToPlayer(player, dataStorage);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean addLocalizedTooltip(Collection<MutableComponent> tooltip) {
        if (super.addLocalizedTooltip(tooltip)) {
            tooltip.add(Component.literal(""));
        }
        if (canSeeClient()) {
            addTooltipInfo(tooltip);
        }
        return true;
    }
}
