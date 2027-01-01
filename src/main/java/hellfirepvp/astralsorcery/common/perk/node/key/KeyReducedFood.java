package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;

public class KeyReducedFood
extends KeyPerk
implements PlayerTickPerk {
    public KeyReducedFood(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        FoodData stats;
        if (side.isServer() && (double)rand.nextFloat() < 0.01 && ((stats = player.getFoodData()).getFoodLevel() < 20 || stats.getSaturationLevel() < 5.0f)) {
            stats.eat(1, 0.3f);
        }
    }
}
