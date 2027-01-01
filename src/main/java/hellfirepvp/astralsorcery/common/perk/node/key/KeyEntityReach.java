package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.UUID;

/** Entities are in reach as far away as blocks are. */
public class KeyEntityReach
extends KeyPerk
implements PlayerTickPerk {
    private static final UUID REACH_ID = UUID.fromString("0a1de7ac-64b5-4b0f-9a7e-0c9cdb4a65b2");

    public KeyEntityReach(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        AttributeInstance entityReach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (!side.isServer() || entityReach == null) {
            return;
        }
        AttributeModifier applied = entityReach.getModifier(REACH_ID);
        double missing = player.getAttributeValue(ForgeMod.BLOCK_REACH.get()) - entityReach.getValue();
        double amount = Math.max(0.0, missing + (applied == null ? 0.0 : applied.getAmount()));
        if (Math.abs(amount - (applied == null ? 0.0 : applied.getAmount())) > 1.0E-4) {
            setBonus(entityReach, amount);
        }
    }

    @Override
    public void removePerkLogic(Player player, LogicalSide side) {
        super.removePerkLogic(player, side);
        if (side.isServer()) {
            setBonus(player.getAttribute(ForgeMod.ENTITY_REACH.get()), 0.0);
        }
    }

    private static void setBonus(@Nullable AttributeInstance entityReach, double amount) {
        if (entityReach == null) {
            return;
        }
        entityReach.removeModifier(REACH_ID);
        if (amount > 0.0) {
            entityReach.addTransientModifier(new AttributeModifier(REACH_ID, "Perk Entity Reach", amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
