package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.research.PerkAllocationType;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkAllocation;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.node.MajorPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;

public class KeyTreeConnector
extends MajorPerk {
    public KeyTreeConnector(ResourceLocation name, float x, float y) {
        super(name, x, y);
        setCategory(CATEGORY_EPIPHANY);
    }

    @Override
    public boolean mayUnlockPerk(PlayerProgress progress, Player player) {
        if (!progress.getPerkData().hasFreeAllocationPoint(player, getSide(player)) || !canSee(player, progress)) {
            return false;
        }
        PlayerPerkData perkData = progress.getPerkData();
        LogicalSide side = getSide(player);
        boolean hasAllAdjacent = true;
        for (AbstractPerk otherPerks : PerkTree.PERK_TREE.getConnectedPerks(side, this)) {
            if (perkData.hasPerkAllocation(otherPerks, PerkAllocationType.UNLOCKED)) continue;
            hasAllAdjacent = false;
            break;
        }
        if (!hasAllAdjacent) {
            return PerkTree.PERK_TREE.getPerkPoints(getSide(player)).stream().map(PerkTreePoint::getPerk).filter(perk -> perk instanceof KeyTreeConnector).anyMatch(perk -> perkData.hasPerkAllocation((AbstractPerk)perk, PerkAllocationType.UNLOCKED));
        }
        return true;
    }

    @Override
    public void onUnlockPerkServer(@Nullable Player player, PerkAllocationType allocationType, PlayerProgress progress, CompoundTag dataStorage) {
        super.onUnlockPerkServer(player, allocationType, progress, dataStorage);
        if (allocationType == PerkAllocationType.UNLOCKED) {
            ListTag listTokens = new ListTag();
            for (AbstractPerk otherPerk : PerkTree.PERK_TREE.getConnectedPerks(LogicalSide.SERVER, this)) {
                ResourceLocation token;
                if (!ResearchManager.forceApplyPerk((ServerPlayer) player, otherPerk, PlayerPerkAllocation.unlock()) || !ResearchManager.grantFreePerkPoint((ServerPlayer) player, token = AstralSorcery.key("connector_tk_" + otherPerk.getRegistryName().getPath()))) continue;
                listTokens.add(StringTag.valueOf((String)token.toString()));
            }
            dataStorage.put("pointtokens", (Tag)listTokens);
        }
    }

    @Override
    public void onRemovePerkServer(Player player, PerkAllocationType allocationType, PlayerProgress progress, CompoundTag dataStorage) {
        super.onRemovePerkServer(player, allocationType, progress, dataStorage);
        if (allocationType == PerkAllocationType.UNLOCKED) {
            ListTag list = dataStorage.getList("pointtokens", 8);
            for (int i = 0; i < list.size(); ++i) {
                ResearchManager.revokeFreePoint((ServerPlayer) player, new ResourceLocation(list.getString(i)));
            }
        }
    }

    @Override
    public void clearCaches(LogicalSide side) {
        super.clearCaches(side);
    }
}
