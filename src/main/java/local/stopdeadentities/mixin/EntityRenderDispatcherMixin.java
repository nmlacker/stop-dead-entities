package local.stopdeadentities.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import local.stopdeadentities.Fade;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @WrapMethod(method = "submit")
    private void stopdeadentities$fade(EntityRenderState state, CameraRenderState camera, double x, double y, double z,
                                       PoseStack pose, SubmitNodeCollector collector, Operation<Void> original) {
        float opacity = ((Fade.State) state).stopdeadentities$opacity();
        if (opacity <= 0) return;
        if (opacity >= 1) {
            original.call(state, camera, x, y, z, pose, collector);
            return;
        }
        Fade.begin(opacity);
        try {
            original.call(state, camera, x, y, z, pose, collector);
        } finally {
            Fade.end();
        }
    }
}
