package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.util.function.IntConsumer;

/** Something invisible that spawns other effects for a while. */
public class FXSource extends EntityVisualFX {

    private final IntConsumer spawner;

    /** @param spawner called every tick with the age of this */
    public FXSource(@Nonnull Vec3 pos, int maxAge, @Nonnull IntConsumer spawner) {
        super(pos.x, pos.y, pos.z);
        this.spawner = spawner;
        setMaxAge(maxAge);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isDead()) {
            spawner.accept(getAge());
        }
    }

    @Nonnull
    @Override
    public RenderType getRenderType() {
        return RenderTypesAS.EFFECT_FX_GENERIC_PARTICLE;
    }

    @Override
    public void renderEffect(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, float partialTick) {}
}
