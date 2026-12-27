package local.stopdeadentities.mixin;

import local.stopdeadentities.Config;
import local.stopdeadentities.Fade;
import local.stopdeadentities.StopDeadEntities;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void stopdeadentities$extract(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        // Render states are reused, so this must be set every time.
        ((Fade.State) state).stopdeadentities$setOpacity(StopDeadEntities.opacity(entity, partialTick));
        if (!StopDeadEntities.handles(entity)) return;
        if (Config.get().removeTipOver) state.deathTime = 0;
        if (Config.get().removeRedTint) state.hasRedOverlay = false;
    }
}
