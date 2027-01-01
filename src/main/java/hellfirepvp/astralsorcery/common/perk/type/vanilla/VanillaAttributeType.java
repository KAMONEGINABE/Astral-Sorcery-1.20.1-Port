package hellfirepvp.astralsorcery.common.perk.type.vanilla;

import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;

public abstract class VanillaAttributeType
extends PerkAttributeType
implements VanillaPerkAttributeType {
    public VanillaAttributeType(ResourceLocation name) {
        super(name);
    }

    @Override
    public void onApply(Player player, LogicalSide side, ModifierSource source) {
        super.onApply(player, side, source);
        refreshAttribute(player);
    }

    @Override
    public void onRemove(Player player, LogicalSide side, boolean removedCompletely, ModifierSource source) {
        super.onRemove(player, side, removedCompletely, source);
        refreshAttribute(player);
    }

    @Override
    public void onModeApply(Player player, ModifierType mode, LogicalSide side) {
        AttributeModifier modifier;
        super.onModeApply(player, mode, side);
        AttributeInstance attr = player.getAttributes().getInstance(getAttribute());
        if (attr == null) {
            return;
        }
        if (side.isClient() && (modifier = attr.getModifier(getID(mode))) != null) {
            if (!(modifier instanceof DynamicAttributeModifier)) {
                attr.removeModifier(getID(mode));
            } else {
                return;
            }
        }
        String name = switch (mode) {
            case ADDITION -> " Add";
            case ADDED_MULTIPLY -> " Multiply Add";
            case STACKING_MULTIPLY -> " Stack Add";
        };
        attr.addTransientModifier(new DynamicAttributeModifier(getID(mode), getDescription() + name, this, mode, player, side));
    }

    @Override
    public void onModeRemove(Player player, ModifierType mode, LogicalSide side, boolean removedCompletely) {
        super.onModeRemove(player, mode, side, removedCompletely);
        AttributeInstance attr = player.getAttributes().getInstance(getAttribute());
        if (attr == null) {
            return;
        }
        attr.removeModifier(getID(mode));
    }

    @Override
    public void refreshAttribute(Player player) {
        AttributeInstance attr = player.getAttributes().getInstance(getAttribute());
        if (attr == null) {
            return;
        }
        double base = attr.getBaseValue();
        if (base == 0.0) {
            attr.setBaseValue(1.0);
        } else {
            attr.setBaseValue(0.0);
        }
        attr.setBaseValue(base);
    }

    public abstract UUID getID(ModifierType var1);

    public abstract String getDescription();

    @Override
    @Nonnull
    public abstract Attribute getAttribute();

    /** Always has the value that the perks of the player currently add up to. The id alone identifies it. */
    static class DynamicAttributeModifier
    extends AttributeModifier {
        private Player player;
        private LogicalSide side;
        private PerkAttributeType type;

        public DynamicAttributeModifier(UUID idIn, String nameIn, PerkAttributeType type, ModifierType mode, Player player, LogicalSide side) {
            this(idIn, nameIn, type, mode.getVanillaAttributeOperation(), player, side);
        }

        public DynamicAttributeModifier(UUID idIn, String nameIn, PerkAttributeType type, AttributeModifier.Operation operationIn, Player player, LogicalSide side) {
            super(idIn, nameIn, operationIn == AttributeModifier.Operation.MULTIPLY_TOTAL ? 1.0 : 0.0, operationIn);
            this.player = player;
            this.side = side;
            this.type = type;
        }

        @Override
        public double getAmount() {
            ModifierType mode = ModifierType.fromVanillaAttributeOperation(getOperation());
            return PerkAttributeHelper.getOrCreateMap(this.player, this.side).getModifier(this.player, ResearchHelper.getProgress(this.player, this.side), this.type, mode) - 1.0f;
        }

        @Override
        public boolean equals(Object o) {
            return super.equals(o);
        }

        @Override
        public int hashCode() {
            return super.hashCode();
        }
    }
}
