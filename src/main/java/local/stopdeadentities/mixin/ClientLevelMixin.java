package local.stopdeadentities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import local.stopdeadentities.MobSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V", at = @At("HEAD"), cancellable = true)
    private void stopdeadentities$bind(double x, double y, double z, SoundEvent event, SoundSource source, float volume, float pitch,
                                       boolean distanceDelay, long seed, CallbackInfo ci) {
        if (distanceDelay || !MobSound.active()) return;
        LivingEntity owner = MobSound.findOwner((ClientLevel) (Object) this, x, y, z, event);
        if (owner == null) return;
        Minecraft.getInstance().getSoundManager().play(new MobSound(event, source, volume, pitch, owner, seed));
        ci.cancel();
    }

    /** Sounds that already name their entity, whether the server or another mod attached it. */
    @WrapOperation(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;"))
    private SoundEngine.PlayResult stopdeadentities$bindAttached(SoundManager manager, SoundInstance sound, Operation<SoundEngine.PlayResult> original,
                                                                 Entity except, Entity entity, Holder<SoundEvent> event, SoundSource source,
                                                                 float volume, float pitch, long seed) {
        boolean bind = MobSound.canBind(entity, event.value());
        return original.call(manager, bind ? new MobSound(event.value(), source, volume, pitch, (LivingEntity) entity, seed) : sound);
    }
}
