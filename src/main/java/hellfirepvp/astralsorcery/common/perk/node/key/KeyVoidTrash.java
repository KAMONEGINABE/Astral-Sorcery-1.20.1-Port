package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class KeyVoidTrash
extends KeyPerk {
    private static final float defaultOreChance = 0.02f;
    private static final List<Item> defaultTrashItems = new ArrayList<Item>(){
        {
            add(Blocks.DIRT.asItem());
            add(Blocks.COBBLESTONE.asItem());
            add(Blocks.ANDESITE.asItem());
            add(Blocks.DIORITE.asItem());
            add(Blocks.GRANITE.asItem());
            add(Blocks.STONE.asItem());
            add(Blocks.GRAVEL.asItem());
        }
    };
    public static final Config CONFIG = new Config("key.void_trash");

    public KeyVoidTrash(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue oreChance;
        private ForgeConfigSpec.ConfigValue<List<String>> trashItems;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.trashItems = cfgBuilder.comment("List items that should count as trash and should be voided.").define("trashItems", defaultTrashItems.stream().map(item -> ForgeRegistries.ITEMS.getKey(item).toString()).collect(Collectors.toList()));
            this.oreChance = cfgBuilder.comment("Chance that a voided drop will instead yield a random ore out of the configured ore table.").defineInRange("oreChance", (double)0.02f, 0.0, 1.0);
        }

        public boolean isTrash(ItemStack stack) {
            String key = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
            return this.trashItems.get().contains(key);
        }

        public double getOreChance() {
            return this.oreChance.get();
        }
    }
}
