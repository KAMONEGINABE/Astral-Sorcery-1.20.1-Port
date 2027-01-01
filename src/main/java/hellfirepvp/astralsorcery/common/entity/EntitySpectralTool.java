/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectPelotrio;
import hellfirepvp.astralsorcery.common.entity.goal.SpectralToolAttackGoal;
import hellfirepvp.astralsorcery.common.entity.goal.SpectralToolBreakGoal;
import hellfirepvp.astralsorcery.common.entity.goal.SpectralToolGoal;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.function.Function;

/** Copy of a tool that helps the wearer of a mantle of Pelotrio for a while. It isn't saved. */
public class EntitySpectralTool extends FlyingMob {

    private static final EntityDataAccessor<ItemStack> DATA_TOOL =
            SynchedEntityData.defineId(EntitySpectralTool.class, EntityDataSerializers.ITEM_STACK);
    private static final int MAX_IDLE_TIME = 30;

    @Nullable
    private LivingEntity owner = null;
    @Nullable
    private SpectralToolGoal task = null;
    private BlockPos startPosition = BlockPos.ZERO;
    private int remainingTime = 0;
    private int idleTime = 0;

    public EntitySpectralTool(EntityType<? extends EntitySpectralTool> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
    }

    /** Fights monsters. */
    @Nonnull
    public static EntitySpectralTool createSword(@Nonnull LivingEntity owner) {
        return create(owner, owner.blockPosition().above(), Items.DIAMOND_SWORD,
                MantleEffectPelotrio.CONFIG.durationSword.get(),
                tool -> new SpectralToolAttackGoal(tool, MantleEffectPelotrio.CONFIG.speedSword.get()));
    }

    /** Mines blocks around the place where it appears. */
    @Nonnull
    public static EntitySpectralTool createPickaxe(@Nonnull LivingEntity owner) {
        return create(owner, owner.blockPosition(), Items.DIAMOND_PICKAXE,
                MantleEffectPelotrio.CONFIG.durationPickaxe.get(),
                tool -> new SpectralToolBreakGoal(tool, MantleEffectPelotrio.CONFIG.speedPickaxe.get(), false));
    }

    /** Fells trees around the place where it appears. */
    @Nonnull
    public static EntitySpectralTool createAxe(@Nonnull LivingEntity owner) {
        return create(owner, owner.blockPosition(), Items.DIAMOND_AXE,
                MantleEffectPelotrio.CONFIG.durationAxe.get(),
                tool -> new SpectralToolBreakGoal(tool, MantleEffectPelotrio.CONFIG.speedAxe.get(), true));
    }

    @Nonnull
    private static EntitySpectralTool create(@Nonnull LivingEntity owner, @Nonnull BlockPos pos, @Nonnull Item item,
                                             int duration,
                                             @Nonnull Function<EntitySpectralTool, SpectralToolGoal> task) {
        EntitySpectralTool tool = new EntitySpectralTool(EntityTypesAS.SPECTRAL_TOOL.get(), owner.level());
        tool.setPos(Vec3.atCenterOf(pos));
        tool.entityData.set(DATA_TOOL, new ItemStack(item));
        tool.startPosition = pos;
        tool.owner = owner;
        tool.remainingTime = duration + tool.random.nextInt(duration);
        tool.task = task.apply(tool);
        tool.goalSelector.addGoal(1, tool.task);
        return tool;
    }

    @Nonnull
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.FLYING_SPEED, 0.85);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_TOOL, ItemStack.EMPTY);
    }

    @Nonnull
    public ItemStack getToolItem() {
        return entityData.get(DATA_TOOL);
    }

    @Nullable
    public LivingEntity getOwner() {
        return owner;
    }

    @Nonnull
    public BlockPos getStartPosition() {
        return startPosition;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            tickClient();
            return;
        }
        idleTime = task != null && task.canContinueToUse() ? 0 : idleTime + 1;
        if (task == null || idleTime >= MAX_IDLE_TIME) {
            discard();
        } else if (--remainingTime <= 0) {
            hurt(DamageSourceAS.stellar(level()), 50F);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void tickClient() {
        if (random.nextFloat() >= 0.2F) return;
        Vec3 pos = position().add(spread(), getBbHeight() / 2 + spread(), spread());
        EffectHelper.sparkle(pos, ColorsAS.CONSTELLATION_TYPE_WEAK, 0.35F + random.nextFloat() * 0.25F,
                30 + random.nextInt(10));
        if (random.nextBoolean()) {
            EffectHelper.sparkle(pos, Color.WHITE, 0.2F + random.nextFloat() * 0.15F, 20 + random.nextInt(10));
        }
    }

    private double spread() {
        return random.nextFloat() * 0.3 * (random.nextBoolean() ? 1 : -1);
    }

    /** It disappears on its own. */
    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canCollideWith(@Nonnull Entity entity) {
        return !(entity instanceof Player);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(@Nonnull Entity entity) {
        if (!(entity instanceof Player) && !(entity instanceof EntitySpectralTool)) {
            super.push(entity);
        }
    }

    @Override
    protected void doPush(@Nonnull Entity entity) {
        if (!(entity instanceof Player) && !(entity instanceof EntitySpectralTool)) {
            super.doPush(entity);
        }
    }
}
