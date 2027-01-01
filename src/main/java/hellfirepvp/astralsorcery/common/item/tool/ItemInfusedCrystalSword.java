package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.util.CelestialStrike;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nonnull;

/** Calls down a celestial strike on what it hits, unless the player sneaks. */
public class ItemInfusedCrystalSword extends ItemCrystalSword {

    private static final int COOLDOWN_TICKS = 120;

    @Override
    public boolean onLeftClickEntity(@Nonnull ItemStack stack, @Nonnull Player player, @Nonnull Entity entity) {
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer)
                && !player.isShiftKeyDown() && !player.getCooldowns().isOnCooldown(this)) {
            CelestialStrike.play(player, serverPlayer.serverLevel(), entity.position());
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return false;
    }
}
