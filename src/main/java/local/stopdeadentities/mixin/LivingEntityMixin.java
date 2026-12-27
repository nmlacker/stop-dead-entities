package local.stopdeadentities.mixin;

import local.stopdeadentities.Config;
import local.stopdeadentities.StopDeadEntities;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$poof(CallbackInfo ci) {
        if (Config.get().removePoofParticles && StopDeadEntities.handles((LivingEntity) (Object) this)) ci.cancel();
    }
}
