package hellfirepvp.astralsorcery.common.perk;

import com.google.common.collect.Lists;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.registry.internal.NamedEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.geom.Point2D;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;

public abstract class PerkConverter
extends NamedEntry {
    public PerkConverter(ResourceLocation id) {
        setRegistryName(id);
    }

    @Nonnull
    public abstract PerkAttributeModifier convertModifier(Player var1, PlayerProgress var2, PerkAttributeModifier var3, @Nullable ModifierSource var4);

    @Nonnull
    public Collection<PerkAttributeModifier> gainExtraModifiers(Player player, PlayerProgress progress, PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
        return Lists.newArrayList();
    }

    public void onApply(Player player, LogicalSide dist) {
    }

    public void onRemove(Player player, LogicalSide dist) {
    }

    public Radius asRangedConverter(Point2D.Float offset, float radius) {
        final PerkConverter thisConverter = this;
        return new Radius(getRegistryName(), offset, radius){

            @Override
            @Nonnull
            public PerkAttributeModifier convertModifierInRange(Player player, PlayerProgress progress, PerkAttributeModifier modifier, AbstractPerk owningPerk) {
                return thisConverter.convertModifier(player, progress, modifier, owningPerk);
            }

            @Override
            @Nonnull
            public Collection<PerkAttributeModifier> gainExtraModifiersInRange(Player player, PlayerProgress progress, PerkAttributeModifier modifier, AbstractPerk owningPerk) {
                return thisConverter.gainExtraModifiers(player, progress, modifier, owningPerk);
            }
        };
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || ((this)).getClass() != o.getClass()) {
            return false;
        }
        PerkConverter that = (PerkConverter)(o);
        return getRegistryName() == that.getRegistryName();
    }

    public int hashCode() {
        return Objects.hash(getRegistryName());
    }

    public abstract static class Radius
    extends PerkConverter {
        private final float radius;
        private final Point2D.Float offset;

        public Radius(ResourceLocation id, Point2D.Float point, float radius) {
            super(id);
            this.offset = point;
            this.radius = radius;
        }

        public float getRadius() {
            return this.radius;
        }

        public Point2D.Float getOffset() {
            return this.offset;
        }

        public Radius withNewRadius(float radius) {
            final Radius thisRadius = this;
            return new Radius(getRegistryName(), thisRadius.getOffset(), radius){

                @Override
                @Nonnull
                public PerkAttributeModifier convertModifierInRange(Player player, PlayerProgress progress, PerkAttributeModifier modifier, AbstractPerk owningPerk) {
                    return thisRadius.convertModifierInRange(player, progress, modifier, owningPerk);
                }

                @Override
                @Nonnull
                public Collection<PerkAttributeModifier> gainExtraModifiersInRange(Player player, PlayerProgress progress, PerkAttributeModifier modifier, AbstractPerk owningPerk) {
                    return thisRadius.gainExtraModifiersInRange(player, progress, modifier, owningPerk);
                }
            };
        }

        protected boolean canAffectPerk(PlayerProgress progress, AbstractPerk otherPerk) {
            return getOffset().distance(otherPerk.getOffset()) <= (double)getRadius();
        }

        @Override
        @Nonnull
        public PerkAttributeModifier convertModifier(Player player, PlayerProgress progress, PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
            if (!(owningSource instanceof AbstractPerk)) {
                return modifier;
            }
            AbstractPerk owningPerk = (AbstractPerk)owningSource;
            if (!canAffectPerk(progress, owningPerk)) {
                return modifier;
            }
            return convertModifierInRange(player, progress, modifier, owningPerk);
        }

        @Override
        @Nonnull
        public Collection<PerkAttributeModifier> gainExtraModifiers(Player player, PlayerProgress progress, PerkAttributeModifier modifier, @Nullable ModifierSource owningSource) {
            if (!(owningSource instanceof AbstractPerk)) {
                return Collections.emptyList();
            }
            AbstractPerk owningPerk = (AbstractPerk)owningSource;
            if (!canAffectPerk(progress, owningPerk)) {
                return Collections.emptyList();
            }
            return gainExtraModifiersInRange(player, progress, modifier, owningPerk);
        }

        @Nonnull
        public abstract PerkAttributeModifier convertModifierInRange(Player var1, PlayerProgress var2, PerkAttributeModifier var3, AbstractPerk var4);

        @Nonnull
        public abstract Collection<PerkAttributeModifier> gainExtraModifiersInRange(Player var1, PlayerProgress var2, PerkAttributeModifier var3, AbstractPerk var4);
    }
}
