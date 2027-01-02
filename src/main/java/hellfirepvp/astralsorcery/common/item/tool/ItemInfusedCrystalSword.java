package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentAttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.util.CelestialStrike;
import hellfirepvp.astralsorcery.common.util.object.CacheReference;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.Collections;
import java.util.UUID;

/** Calls down a celestial strike on what it hits, unless the player sneaks. */
public class ItemInfusedCrystalSword extends ItemCrystalSword implements EquipmentAttributeModifierProvider {

    private static final CacheReference<PerkAttributeModifier> MODIFIER = new CacheReference<>(() ->
            new DynamicAttributeModifier(UUID.fromString("bf154d57-22ca-4b62-822e-2ad09df5f1e8"),
                    PerkAttributeTypesAS.ATTR_TYPE_INC_CRIT_CHANCE, ModifierType.ADDITION, 5F));


    private static final int COOLDOWN_TICKS = 120;

    @Override
    public boolean onLeftClickEntity(@Nonnull ItemStack stack, @Nonnull Player player, @Nonnull Entity entity) {
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer)
                && !player.isShiftKeyDown() && !player.getCooldowns().isOnCooldown(this)
                && ResearchHelper.getProgress(player, LogicalSide.SERVER).doPerkAbilities()) {
            CelestialStrike.play(player, serverPlayer.serverLevel(), entity.position());
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return false;
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(ItemStack stack, Player player, LogicalSide side,
                                                          boolean ignoreRequirements) {
        return Collections.singletonList(MODIFIER.get());
    }
}
