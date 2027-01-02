/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.armor;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffectRegistry;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectVicio;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentAttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.util.object.CacheReference;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Armor for the chest that has the effect of the constellation it's attuned to.
 *
 * <p>An unattuned mantle is crafted first, and then attuned to a constellation
 * at an altar focused on it.</p>
 */
public class ItemMantle extends ArmorItem implements EquipmentAttributeModifierProvider {

    private static final CacheReference<PerkAttributeModifier> MODIFIER = new CacheReference<>(() ->
            new DynamicAttributeModifier(UUID.fromString("aae54b9d-e1c8-4e74-8ac6-efa06093bd1a"),
                    PerkAttributeTypesAS.ATTR_TYPE_MINING_SIZE, ModifierType.ADDITION, 2F));


    @Nullable
    private final ResourceLocation constellation;

    public ItemMantle(@Nullable ResourceLocation constellation) {
        super(MantleArmorMaterial.INSTANCE, Type.CHESTPLATE,
                new Properties().stacksTo(1));
        this.constellation = constellation;
    }

    /**
     * Returns the constellation this mantle is attuned to, or null for a mantle that isn't attuned yet.
     */
    @Nullable
    public ResourceLocation getConstellation() {
        return constellation;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        IConstellation mantleConstellation = ConstellationRegistry.getConstellation(getConstellation());
        if (mantleConstellation != null) {
            tooltip.add(mantleConstellation.getConstellationName().withStyle(ChatFormatting.BLUE));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /**
     * @param expected the constellation that the mantle has to be attuned to, or null for any
     * @return the effect of the mantle that someone wears, unless it's disabled
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public static <T extends MantleEffect> T getEffect(@Nullable LivingEntity entity,
                                                       @Nullable IWeakConstellation expected) {
        if (entity == null || !(entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ItemMantle mantle)
                || expected != null && !expected.getRegistryName().equals(mantle.constellation)) {
            return null;
        }
        MantleEffect effect = MantleEffectRegistry.getEffectForItem(mantle);
        return effect != null && effect.getConfig().enabled.get() ? (T) effect : null;
    }

    @Override
    public boolean canElytraFly(@Nonnull ItemStack stack, @Nonnull LivingEntity entity) {
        return MantleEffectVicio.isUsableElytra(entity);
    }

    @Override
    public boolean elytraFlightTick(@Nonnull ItemStack stack, @Nonnull LivingEntity entity, int flightTicks) {
        return MantleEffectVicio.isUsableElytra(entity);
    }

    @Nullable
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity,
                                   EquipmentSlot slot, @Nullable String type) {
        return AstralSorcery.MODID + ":textures/model/armor/mantle.png";
    }

    @Override
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    public void initializeClient(@Nonnull java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @javax.annotation.Nullable
            private hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle armorModel;

            @Override
            public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
                    net.minecraft.world.entity.LivingEntity entity,
                    net.minecraft.world.item.ItemStack stack,
                    net.minecraft.world.entity.EquipmentSlot slot,
                    net.minecraft.client.model.HumanoidModel<?> original) {
                hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle model = armorModel;
                if (model == null) {
                    model = new hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle(
                            net.minecraft.client.Minecraft.getInstance().getEntityModels()
                                    .bakeLayer(hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle.LAYER));
                    armorModel = model;
                }
                model.attackTime = original.attackTime;
                model.riding     = original.riding;
                model.young      = original.young;
                return model;
            }
        });
    }

    /** Leather that is imbued with stardust. */
    public enum MantleArmorMaterial implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(@Nonnull Type type) {
            return 486;
        }

        @Override
        public int getDefenseForType(@Nonnull Type type) {
            return type == Type.CHESTPLATE ? 7 : 0;
        }

        @Override
        public int getEnchantmentValue() {
            return 24;
        }

        @Nonnull
        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Nonnull
        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ItemsAS.STARDUST.get());
        }

        @Nonnull
        @Override
        public String getName() {
            return AstralSorcery.MODID + ":mantle";
        }

        @Override
        public float getToughness() {
            return 1.5F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0F;
        }
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(ItemStack stack, Player player, LogicalSide side,
                                                          boolean ignoreRequirements) {
        return !ConstellationsAS.EVORSIO.getRegistryName().equals(constellation) ? Collections.emptyList()
                : Collections.singletonList(MODIFIER.get());
    }
}
