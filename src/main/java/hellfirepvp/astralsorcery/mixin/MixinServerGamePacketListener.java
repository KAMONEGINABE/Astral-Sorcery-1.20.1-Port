package hellfirepvp.astralsorcery.mixin;

import hellfirepvp.astralsorcery.common.entity.InteractableEntity;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Players who hit an item entity are disconnected, because that isn't possible in vanilla.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class MixinServerGamePacketListener {

    @Shadow
    public ServerPlayer player;

    @Inject(
        method = "handleInteract",
        at = @At(value = "INVOKE",
                target = "Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;dispatch(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket$Handler;)V"),
        cancellable = true
    )
    private void allowInteractableEntity(ServerboundInteractPacket packet, CallbackInfo ci) {
        Entity entity = packet.getTarget(player.serverLevel());
        if (!(entity instanceof InteractableEntity)) return;
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(InteractionHand hand) {
                // Works in vanilla
            }

            @Override
            public void onInteraction(InteractionHand hand, Vec3 location) {
                // Works in vanilla
            }

            @Override
            public void onAttack() {
                player.attack(entity);
                ci.cancel();
            }
        });
    }
}
