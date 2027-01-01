package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.LogicalSide;

import java.util.UUID;

public class KeyStepAssist extends KeyPerk {

    private static final UUID STEP_HEIGHT_ID = UUID.fromString("5f4b9a0e-6c52-4f0e-9c0f-2b6a3e0f9d41");

    public KeyStepAssist(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void applyPerkLogic(Player player, LogicalSide side) {
        super.applyPerkLogic(player, side);
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (side.isServer() && stepHeight != null && stepHeight.getModifier(STEP_HEIGHT_ID) == null) {
            stepHeight.addTransientModifier(new AttributeModifier(STEP_HEIGHT_ID, "Perk Step Assist", 0.5,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    @Override
    public void removePerkLogic(Player player, LogicalSide side) {
        super.removePerkLogic(player, side);
        AttributeInstance stepHeight = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (side.isServer() && stepHeight != null) {
            stepHeight.removeModifier(STEP_HEIGHT_ID);
        }
    }
}
