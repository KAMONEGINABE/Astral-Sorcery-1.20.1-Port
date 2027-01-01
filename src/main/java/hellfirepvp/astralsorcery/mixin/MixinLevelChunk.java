package hellfirepvp.astralsorcery.mixin;

import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells the starlight network about every block change, since a block can get in the way of starlight. */
@Mixin(LevelChunk.class)
public class MixinLevelChunk {

    @Shadow
    @Final
    Level level;

    @Inject(method = "setBlockState", at = @At("RETURN"))
    public void informStarlightNetwork(BlockPos pos, BlockState state, boolean isMoving,
                                       CallbackInfoReturnable<BlockState> cir) {
        BlockState old = cir.getReturnValue();
        if (old != null && old.getBlock() != state.getBlock() && level instanceof ServerLevel serverLevel
                && serverLevel.getServer().isSameThread()) {
            StarlightNetworkHelper.onBlockChange(serverLevel, pos, old.getBlock(), state.getBlock());
        }
    }
}
