/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.event;

import hellfirepvp.astralsorcery.common.lib.EnchantmentsAS;
import hellfirepvp.astralsorcery.common.util.RecipeHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/** Smelts the drops of blocks that are mined with the Scorching Heat enchantment. */
public class EventHandlerMining {

    @SubscribeEvent
    public void onBlockBreak(@Nonnull BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getLevel().isClientSide()) {
            return;
        }

        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        if (hasScorchingHeat(player.getMainHandItem())) {
            applyScorchingHeatSmelt(event, player, pos, state);
        }
    }

    /**
     * Returns true if the stack has the Scorching Heat enchantment AND no Silk Touch.
     * Silk Touch is normally incompatible at the enchanting table, but guard defensively.
     */

    private boolean hasScorchingHeat(@Nonnull ItemStack tool) {
        if (tool.isEmpty()) return false;
        if (EnchantmentHelper.getEnchantments(tool).getOrDefault(Enchantments.SILK_TOUCH, 0) > 0) return false;
        return EnchantmentHelper.getEnchantments(tool).getOrDefault(EnchantmentsAS.SCORCHING_HEAT.get(), 0) > 0;
    }

    /**
     * Scorching Heat enchantment: smelts block drops in-place, with Fortune scaling.
     * Spawns smelting XP orbs for each converted stack.
     * Cancels the original break event and handles block removal + drops manually.
     */

    private void applyScorchingHeatSmelt(@Nonnull BlockEvent.BreakEvent event,
                                          @Nonnull ServerPlayer player,
                                          @Nonnull BlockPos pos,
                                          @Nonnull BlockState state) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        ItemStack tool = player.getMainHandItem();
        int fortuneLevel = EnchantmentHelper.getEnchantments(tool).getOrDefault(Enchantments.BLOCK_FORTUNE, 0);

        List<ItemStack> drops = Block.getDrops(state, serverLevel, pos,
                serverLevel.getBlockEntity(pos), player, tool);
        if (drops.isEmpty()) return;

        boolean anyConverted = false;
        float totalSmeltXp = 0f;

        for (int i = 0; i < drops.size(); i++) {
            ItemStack drop = drops.get(i);
            if (drop.isEmpty()) continue;

            Optional<Tuple<ItemStack, Float>> result = RecipeHelper.findSmeltingResult(serverLevel, drop);
            if (result.isEmpty()) continue;

            ItemStack smeltedItem = result.get().getA().copy();
            float recipeXp = result.get().getB();

            // Don't re-smelt block drops (e.g. stone → stone via smelting is fine, but
            // avoid converting blocks that smelt to themselves or nonsensical results)
            if (smeltedItem.getItem() instanceof BlockItem) continue;

            // Fortune multiplier: each extra fortune level adds a chance for +1 bonus stack
            int countMult = 1;
            if (fortuneLevel > 0) {
                int bonus = Math.max(0, serverLevel.getRandom().nextInt(fortuneLevel + 2) - 1);
                countMult = 1 + bonus;
            }

            smeltedItem.setCount(smeltedItem.getCount() * drop.getCount() * countMult);
            totalSmeltXp += recipeXp * drop.getCount() * countMult;
            drops.set(i, smeltedItem);
            anyConverted = true;
        }

        if (!anyConverted) return;

        event.setCanceled(true);
        serverLevel.removeBlock(pos, false);
        state.getBlock().popExperience(serverLevel, pos, event.getExpToDrop());

        Vec3 center = Vec3.atCenterOf(pos);
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) {
                Block.popResource(serverLevel, pos, stack);
            }
        }

        // Smelting experience orbs
        if (totalSmeltXp > 0f) {
            int iExp = (int) totalSmeltXp;
            if (totalSmeltXp - iExp > serverLevel.getRandom().nextFloat()) iExp++;
            if (iExp >= 1) {
                ExperienceOrb.award(serverLevel, center, iExp);
            }
        }
    }
}
