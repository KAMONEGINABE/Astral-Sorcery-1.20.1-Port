package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActivePlayerAttunementRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Flies the camera around the altar while the player is attuned, who hovers above it and can't move.
 * They can still sneak to stop.
 */
@OnlyIn(Dist.CLIENT)
public final class AttunementCameraEffect {

    public static final AttunementCameraEffect INSTANCE = new AttunementCameraEffect();

    private static final int TICKS_PER_CIRCLE = ActivePlayerAttunementRecipe.DURATION / 2;

    @Nullable
    private BlockEntityAttunementAltar altar;
    @Nullable
    private ActivePlayerAttunementRecipe recipe;
    @Nullable
    private Entity camera;

    private AttunementCameraEffect() {}

    public void start(@Nonnull BlockEntityAttunementAltar atAltar, @Nonnull ActivePlayerAttunementRecipe active) {
        altar = atAltar;
        recipe = active;
    }

    /** Called every tick after the player moved. */
    public void tick() {
        BlockEntityAttunementAltar atAltar = altar;
        ActivePlayerAttunementRecipe active = recipe;
        if (atAltar == null || active == null) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || atAltar.getLevel() != player.level() || atAltar.isRemoved()
                || atAltar.getActiveRecipe() != active) {
            stop();
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(atAltar.getBlockPos());
        Entity view = camera;
        if (view == null) {
            // Has no size or movement of its own, and only exists for the camera
            view = new Marker(EntityType.MARKER, player.level());
            camera = view;
            lookAtAltar(view, center, active.getTick());
            view.setOldPosAndRot();
            Minecraft.getInstance().setCameraEntity(view);
        }
        view.setOldPosAndRot();
        lookAtAltar(view, center, active.getTick());

        player.getAbilities().flying = false;
        double bob = (Math.sin(active.getTick() * Math.PI / 20) / 2 + 0.5) * 0.2;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(center.add(0, ActivePlayerAttunementRecipe.HOVER_HEIGHT + bob, 0));
        player.setYRot(0F);
        player.setXRot(0F);
        player.yHeadRot = 0F;
        player.yBodyRot = 0F;
    }

    /** One circle outwards, then one that comes closer again. */
    private static void lookAtAltar(@Nonnull Entity view, @Nonnull Vec3 center, int tick) {
        float step = (tick % TICKS_PER_CIRCLE) / 2F;
        double radius = tick < TICKS_PER_CIRCLE ? 5 + step * 0.025 : 10 - step * 0.01;
        double angle = Math.toRadians(tick * 360D / TICKS_PER_CIRCLE);
        Vec3 pos = center.add(Math.cos(angle) * radius, 6, Math.sin(angle) * radius);
        Vec3 direction = center.add(0, 0.5, 0).subtract(pos);
        view.setPos(pos);
        view.setXRot((float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
        float yaw = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90F;
        // Keeps turning in one direction, or the camera would spin back once per circle
        view.setYRot(view.yRotO + Mth.wrapDegrees(yaw - view.yRotO));
    }

    private void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (camera != null && mc.getCameraEntity() == camera && mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
        altar = null;
        recipe = null;
        camera = null;
    }

    @SubscribeEvent
    public void onRenderHand(@Nonnull RenderHandEvent event) {
        if (camera != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogout(@Nonnull ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
