package hellfirepvp.astralsorcery.mixin.accessor;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(AreaEffectCloud.class)
public interface AreaEffectCloudAccessor {

    @Accessor("effects")
    List<MobEffectInstance> astralSorcery$getEffects();
}
