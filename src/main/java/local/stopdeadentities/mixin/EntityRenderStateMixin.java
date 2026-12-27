package local.stopdeadentities.mixin;

import local.stopdeadentities.Fade;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements Fade.State {
    @Unique private float stopdeadentities$opacity = 1;

    @Override public float stopdeadentities$opacity() { return stopdeadentities$opacity; }
    @Override public void stopdeadentities$setOpacity(float opacity) { stopdeadentities$opacity = opacity; }
}
