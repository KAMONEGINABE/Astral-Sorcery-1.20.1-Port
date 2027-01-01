package hellfirepvp.astralsorcery.common.perk.source.provider;

import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSourceProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.LogicalSide;

public class PerkSourceProvider
extends ModifierSourceProvider<AbstractPerk> {
    public PerkSourceProvider() {
        super(ModifierManager.PERK_PROVIDER_KEY);
    }

    @Override
    protected void update(ServerPlayer playerEntity) {
    }

    @Override
    protected void removeModifiers(ServerPlayer playerEntity) {
    }

    @Override
    public void serialize(AbstractPerk source, FriendlyByteBuf buf) {
        buf.writeResourceLocation(source.getRegistryName());
    }

    @Override
    public AbstractPerk deserialize(FriendlyByteBuf buf) {
        ResourceLocation perkKey = buf.readResourceLocation();
        return PerkTree.PERK_TREE.getPerk(LogicalSide.CLIENT, perkKey).orElse(null);
    }
}
