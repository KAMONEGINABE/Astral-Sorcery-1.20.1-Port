package hellfirepvp.astralsorcery.common.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/** A dropped item that rays of light shine from, if it has a color. */
public class EntityItemHighlighted extends ItemEntity {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(EntityItemHighlighted.class, EntityDataSerializers.INT);
    private static final int NO_COLOR = 0xFF000000;
    private static final int REPLACEMENT_CHECK_TICKS = 5;

    @Nullable
    private ItemEntity replacedEntity = null;

    public EntityItemHighlighted(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_COLOR, NO_COLOR);
    }

    public void applyColor(@Nullable Color color) {
        this.entityData.set(DATA_COLOR, color == null ? NO_COLOR : color.getRGB() & 0xFFFFFF);
    }

    @Nullable
    public Color getHighlightColor() {
        int color = this.entityData.get(DATA_COLOR);
        return color == NO_COLOR ? null : new Color(color);
    }

    /** @param replacedEntity the usual item entity that this takes the place of */
    public void setReplacedEntity(@Nullable ItemEntity replacedEntity) {
        this.replacedEntity = replacedEntity;
    }

    @Override
    public void tick() {
        boolean wasOnGround = onGround();
        super.tick();
        if (wasOnGround != onGround()) {
            refreshDimensions();
        }
        if (!level().isClientSide() && tickCount < REPLACEMENT_CHECK_TICKS && isReplacedEntityFake()) {
            discard();
        }
    }

    /** The give command drops an item that is only there to look at, its replacement must not be a real one. */
    private boolean isReplacedEntityFake() {
        return replacedEntity != null && !replacedEntity.isAlive() && replacedEntity.hasPickUpDelay()
                && replacedEntity.getAge() == getItem().getEntityLifespan(level()) - 1;
    }

    @Nonnull
    @Override
    public EntityDimensions getDimensions(@Nonnull Pose pose) {
        return onGround() ? getType().getDimensions() : EntityType.ITEM.getDimensions();
    }
}
