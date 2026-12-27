package local.stopdeadentities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.function.Predicate;
import local.stopdeadentities.StopDeadEntities;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @ModifyExpressionValue(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private static Predicate<Entity> stopdeadentities$pick(Predicate<Entity> original) {
        return StopDeadEntities.skipCorpses(original);
    }

    /** Weapons with their own reach, such as spears, look for a target here instead. */
    @ModifyExpressionValue(method = "raycastHitResult",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private Predicate<Entity> stopdeadentities$raycast(Predicate<Entity> original) {
        return StopDeadEntities.skipCorpses(original);
    }
}
