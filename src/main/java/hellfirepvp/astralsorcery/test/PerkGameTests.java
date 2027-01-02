/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.data.research.PerkAllocationType;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkAllocation;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.data.research.ResearchProgression;
import hellfirepvp.astralsorcery.common.item.gem.GemAttributeHelper;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.DynamicModifierHelper;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.data.PerkTypeHandler;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.perk.node.focus.FocusPerk;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyCheatDeath;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyEntityReach;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyStepAssist;
import hellfirepvp.astralsorcery.common.perk.node.root.RootAevitas;
import hellfirepvp.astralsorcery.common.perk.node.root.RootVicio;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketMajorPerk;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_CHANCE;
import static hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS.ATTR_TYPE_MINING_SIZE;

/** Tests for the perk tree, the attributes it grants and the perks with effects of their own. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class PerkGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final LogicalSide SERVER = LogicalSide.SERVER;

    /** Grants a perk without the rules for unlocking perks. */
    static AbstractPerk allocate(Player player, Class<? extends AbstractPerk> type) {
        AbstractPerk perk = PerkTree.PERK_TREE.getPerk(SERVER, type::isInstance).orElseThrow();
        ResearchHelper.getProgress(player, SERVER).getPerkData()
                .applyPerkAllocation(perk, PlayerPerkAllocation.unlock(), false);
        PerkEffectHelper.modifySource(player, SERVER, perk, PerkEffectHelper.Action.ADD);
        return perk;
    }

    private static PlayerPerkData perks(Player player) {
        return ResearchHelper.getProgress(player, SERVER).getPerkData();
    }

    private static float attribute(Player player, PerkAttributeType type, float base) {
        return PerkAttributeHelper.getOrCreateMap(player, SERVER).modifyValue(player,
                ResearchHelper.getProgress(player, SERVER), type, base);
    }

    private static AbstractPerk perk(String name) {
        return PerkTree.PERK_TREE.getPerk(SERVER, AstralSorcery.key(name)).orElseThrow();
    }

    private static List<AbstractPerk> allPerks() {
        return PerkTree.PERK_TREE.getPerkPoints(SERVER).stream().map(PerkTreePoint::getPerk)
                .collect(Collectors.toList());
    }

    @GameTest(template = PLATFORM)
    public void testWholePerkTreeIsLoadedAndReachable(GameTestHelper helper) {
        List<AbstractPerk> perks = allPerks();
        helper.assertTrue(perks.size() == 417, "Expected 417 perks, was " + perks.size());
        helper.assertTrue(perks.stream().filter(RootPerk.class::isInstance).count() == 5, "There are 5 roots");
        for (AbstractPerk perk : perks) {
            helper.assertTrue(perk.getCustomPerkType() == null || PerkTypeHandler.hasCustomType(perk.getCustomPerkType()),
                    "Unknown type of " + perk.getRegistryName());
        }
        Set<AbstractPerk> reached = new HashSet<>();
        Deque<AbstractPerk> open = new ArrayDeque<>(List.of(perk("aevitas")));
        while (!open.isEmpty()) {
            AbstractPerk next = open.pop();
            if (reached.add(next)) {
                open.addAll(PerkTree.PERK_TREE.getConnectedPerks(SERVER, next));
            }
        }
        perks.removeAll(reached);
        helper.assertTrue(perks.isEmpty(), "Not connected to a root: "
                + perks.stream().map(AbstractPerk::getRegistryName).toList());
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testPerksAreUnlockedAlongTheTree(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            PlayerProgress progress = ResearchHelper.getProgress(player, SERVER);
            AbstractPerk root = perk("aevitas");
            AbstractPerk first = perk("aevitas_life_armor_1");
            AbstractPerk second = perk("aevitas_life_armor_2");
            helper.assertTrue(!root.mayUnlockPerk(progress, player), "Needs attunement");

            for (var constellation : List.of(ConstellationsAS.AEVITAS, ConstellationsAS.VICIO)) {
                progress.discoverConstellation(constellation.getRegistryName());
            }
            ResearchManager.setAttunedConstellation(player, ConstellationsAS.AEVITAS);
            helper.assertTrue(perks(player).hasPerkEffect(root), "Attuning unlocks the root");
            helper.assertTrue(player.getMaxHealth() == 22, "The root grants a heart, was " + player.getMaxHealth());
            int points = perks(player).getAvailablePerkPoints(player, SERVER);

            ResearchManager.setExp(player, 100_000);
            int level = perks(player).getPerkLevel(player, SERVER);
            int gained = perks(player).getAvailablePerkPoints(player, SERVER) - points;
            helper.assertTrue(level > 10 && gained == level - 1, "Level " + level + " gave " + gained + " points");

            helper.assertTrue(!second.mayUnlockPerk(progress, player), "Must be next to an unlocked perk");
            helper.assertTrue(!perk("vicio").mayUnlockPerk(progress, player), "Other roots stay locked");
            helper.assertTrue(first.mayUnlockPerk(progress, player), "Next to the root");
            helper.assertTrue(ResearchManager.applyPerk(player, first, PlayerPerkAllocation.unlock()), "Must unlock");
            helper.assertTrue(second.mayUnlockPerk(progress, player), "Reached");
            helper.assertTrue(perks(player).getAvailablePerkPoints(player, SERVER) == points + gained - 1,
                    "A perk costs a point");

            ResearchManager.setAttunedConstellation(player, ConstellationsAS.VICIO);
            helper.assertTrue(perks(player).getAllocatedPerks(PerkAllocationType.UNLOCKED).size() == 1
                    && perks(player).hasPerkEffect(perk("vicio")), "Only the other root is unlocked");
            helper.assertTrue(player.getMaxHealth() == 20 && perks(player).getPerkExp() == 0, "All is lost");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testSealsSuspendPerksAndReturn(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            AbstractPerk perk = allocate(player, RootAevitas.class);
            helper.assertTrue(player.getMaxHealth() == 22, "Applied");
            helper.assertTrue(!ResearchManager.breakPerkSeal(player, perk), "Is not sealed yet");
            helper.assertTrue(ResearchManager.applyPerkSeal(player, perk), "Must seal");
            helper.assertTrue(player.getMaxHealth() == 20 && !perks(player).hasPerkEffect(perk), "Suspended");
            helper.assertTrue(ResearchManager.breakPerkSeal(player, perk), "Must break the seal");
            helper.assertTrue(player.getMaxHealth() == 22, "Applied again");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testGemsGrantTheirModifiersInSlots(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            ItemStack gem = new ItemStack(ItemsAS.PERK_GEM_DAY.get());
            helper.assertTrue(GemAttributeHelper.rollGem(gem), "Must be able to roll");
            int expected = DynamicModifierHelper.getStaticModifiers(gem).size();
            helper.assertTrue(expected > 0, "Needs modifiers");

            GemSocketMajorPerk slot = (GemSocketMajorPerk) allocate(player, GemSocketMajorPerk.class);
            int before = slot.getPerkData(player, SERVER).size();
            helper.assertTrue(slot.setContainedItem(player, SERVER, gem.copy()), "Must fit");
            helper.assertTrue(ItemStack.matches(slot.getContainedItem(player, SERVER), gem), "Must be kept");
            helper.assertTrue(slot.getModifiers(player, SERVER, false).size() == expected, "All modifiers apply");

            PlayerProgress loaded = new PlayerProgress();
            loaded.readFromNBT(ResearchHelper.getProgress(player, SERVER).writeToNBT(), SERVER);
            helper.assertTrue(loaded.getPerkData().getData(slot).size() == before + 1, "The gem must be saved");

            slot.dropItemToPlayer(player);
            helper.assertTrue(player.getInventory().contains(gem)
                    && slot.getContainedItem(player, SERVER).isEmpty(), "Must be returned");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testEquipmentGrantsAttributes(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.INFUSED_CRYSTAL_SWORD.get()), player -> {
            player.doTick();
            helper.assertTrue(attribute(player, ATTR_TYPE_INC_CRIT_CHANCE, 0) == 5, "Sword: 5 percent");
            player.getInventory().setItem(player.getInventory().selected,
                    new ItemStack(ItemsAS.INFUSED_CRYSTAL_PICKAXE.get()));
            player.doTick();
            helper.assertTrue(attribute(player, ATTR_TYPE_INC_CRIT_CHANCE, 0) == 0, "The sword is gone");
            helper.assertTrue(attribute(player, ATTR_TYPE_MINING_SIZE, 0) == 1, "Pickaxe: size 1");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testInfusedPickaxeMinesAPlaneUnlessTurnedOff(GameTestHelper helper) {
        for (boolean enabled : new boolean[] {false, true}) {
            CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.INFUSED_CRYSTAL_PICKAXE.get()), player -> {
                BlockPos.betweenClosed(1, 2, 1, 7, 4, 7).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
                BlockPos.betweenClosed(2, 2, 5, 6, 5, 5).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
                player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
                player.moveTo(helper.absolutePos(new BlockPos(4, 2, 3)).getCenter().subtract(0, 0.5, 0));
                player.setYRot(0);
                player.setYHeadRot(0);
                player.setXRot(0);
                ResearchHelper.getProgress(player, SERVER).setUsePerkAbilities(enabled);
                player.doTick();
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 5))), "Must mine");
                long left = BlockPos.betweenClosedStream(3, 2, 5, 5, 4, 5)
                        .filter(pos -> helper.getBlockState(pos).is(Blocks.STONE)).count();
                helper.assertTrue(left == (enabled ? 0 : 8), "Left with abilities " + enabled + ": " + left);
                helper.assertBlockPresent(Blocks.STONE, 2, 3, 5);
                float max = AlignmentChargeHandler.INSTANCE.getMaximumCharge(player, SERVER);
                helper.assertTrue(AlignmentChargeHandler.INSTANCE.getCurrentCharge(player, SERVER) >= max - 16, "Cost");
            });
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testResettingProgressLeavesNothing(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            ResearchManager.forceMaximizeAll(player);
            ResearchManager.togglePerkAbilities(player);
            ResearchManager.wipeProgress(player);
            CompoundTag left = ResearchHelper.getProgress(player, SERVER).writeToNBT();
            PlayerProgress fresh = new PlayerProgress();
            fresh.forceGainResearch(ResearchProgression.DISCOVERY);
            helper.assertTrue(left.equals(fresh.writeToNBT()), "Left: " + left);
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testKeyPerksChangeThePlayer(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            float step = player.getStepHeight();
            AbstractPerk stepAssist = allocate(player, KeyStepAssist.class);
            helper.assertTrue(player.getStepHeight() > step, "Must step higher");
            PerkEffectHelper.modifySource(player, SERVER, stepAssist, PerkEffectHelper.Action.REMOVE);
            helper.assertTrue(player.getStepHeight() == step, "Must step as before");

            AbstractPerk reach = allocate(player, KeyEntityReach.class);
            player.doTick();
            helper.assertTrue(player.getAttributeValue(ForgeMod.ENTITY_REACH.get())
                    == player.getAttributeValue(ForgeMod.BLOCK_REACH.get()), "Must reach entities like blocks");
            PerkEffectHelper.modifySource(player, SERVER, reach, PerkEffectHelper.Action.REMOVE);
            helper.assertTrue(player.getAttributeValue(ForgeMod.ENTITY_REACH.get()) == 3, "Reach as before");

            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            player.invulnerableTime = 0;
            allocate(player, KeyCheatDeath.class);
            player.hurt(player.damageSources().generic(), 1000);
            helper.assertTrue(player.isAlive(), "Must not die the first time");
        });
        helper.succeed();
    }

    /** Runs the effects of all perks at once: ticking, attacking, being attacked, mining and leaving. */
    @GameTest(template = PLATFORM)
    public void testAllPerksTogether(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.INFUSED_CRYSTAL_SWORD.get()), player -> {
            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            helper.getLevel().addNewPlayer(player);
            try {
                ResearchHelper.getProgress(player, SERVER)
                        .discoverConstellation(ConstellationsAS.DISCIDIA.getRegistryName());
                ResearchManager.setAttunedConstellation(player, ConstellationsAS.DISCIDIA);
                // Players can only have one focus, as those turn all other modifiers into something else
                List<AbstractPerk> perks = allPerks().stream().filter(perk -> !(perk instanceof FocusPerk)).toList();
                for (AbstractPerk perk : perks) {
                    ResearchManager.forceApplyPerk(player, perk, PlayerPerkAllocation.unlock());
                }
                helper.assertTrue(perks(player).getAllocatedPerks(PerkAllocationType.UNLOCKED).size() == perks.size(),
                        "All perks should be unlocked");
                float maxHealth = player.getMaxHealth();
                helper.assertTrue(maxHealth > 40, "Many perks grant health, was " + maxHealth);
                for (int i = 0; i < 60; i++) {
                    player.doTick();
                }
                Cow cow = helper.spawn(EntityType.COW, 4, 2, 4);
                cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                cow.setHealth(1000);
                double exp = perks(player).getPerkExp();
                for (int i = 0; i < 20; i++) {
                    cow.invulnerableTime = 0;
                    player.invulnerableTime = 0;
                    player.attack(cow);
                    player.hurt(player.damageSources().mobAttack(cow), 2);
                    player.doTick();
                }
                helper.assertTrue(cow.getHealth() < 1000 && player.isAlive(), "The attacks must hit");
                helper.assertTrue(perks(player).getPerkExp() > exp, "Fighting must grant perk experience");
                cow.discard();

                CompoundTag saved = ResearchHelper.getProgress(player, SERVER).writeToNBT();
                PlayerProgress loaded = new PlayerProgress();
                loaded.readFromNBT(saved, SERVER);
                Collection<AbstractPerk> granted = loaded.getPerkData().getEffectGrantingPerks();
                helper.assertTrue(granted.size() == perks.size(), "All perks must be saved, was " + granted.size());

                PerkEffectHelper.onPlayerDisconnectEvent(player);
                helper.assertTrue(player.getMaxHealth() == 20, "Nothing may be left, was " + player.getMaxHealth());
                PerkEffectHelper.onPlayerConnectEvent(player);
                helper.assertTrue(player.getMaxHealth() == maxHealth, "All must be back");
            } finally {
                PerkEffectHelper.onPlayerDisconnectEvent(player);
                helper.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
        });
        helper.succeed();
    }

    /** Every focus converts the modifiers of the other perks, and gives them back. */
    @GameTest(template = PLATFORM)
    public void testFocusPerksConvertAndRestoreModifiers(GameTestHelper helper) {
        List<AbstractPerk> focuses = allPerks().stream().filter(FocusPerk.class::isInstance).toList();
        helper.assertTrue(focuses.size() == 4, "Expected 4 focuses, was " + focuses.size());
        for (AbstractPerk focus : focuses) {
            CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
                allocate(player, RootAevitas.class);
                allocate(player, RootVicio.class);
                ResearchManager.forceApplyPerk(player, focus, PlayerPerkAllocation.unlock());
                player.doTick();
                helper.assertTrue(perks(player).hasPerkEffect(focus), "Must apply " + focus.getRegistryName());
                ResearchManager.removePerk(player, focus, PlayerPerkAllocation.unlock());
                helper.assertTrue(player.getMaxHealth() == 22, "Must be as before " + focus.getRegistryName()
                        + ", was " + player.getMaxHealth());
            });
        }
        helper.succeed();
    }
}
