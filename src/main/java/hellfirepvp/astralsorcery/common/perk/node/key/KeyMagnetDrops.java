package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import java.util.ArrayList;

public class KeyMagnetDrops
extends KeyPerk {
    public KeyMagnetDrops(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.LOW, this::onEntityLoot);
    }

    private void onEntityLoot(LivingDropsEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        DamageSource source = event.getSource();
        if (source.getEntity() != null && source.getEntity() instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) source.getEntity(), side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            ArrayList<ItemEntity> remaining = new ArrayList<ItemEntity>();
            for (ItemEntity drop : event.getDrops()) {
                ItemStack remain = ItemUtils.dropItemToPlayer(player, drop.getItem());
                if (remain.isEmpty()) continue;
                ItemEntity newDrop = new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), ItemStack.EMPTY);
                newDrop.restoreFrom(drop);
                remaining.add(newDrop);
            }
            event.getDrops().clear();
            event.getDrops().addAll(remaining);
        }
    }
}
