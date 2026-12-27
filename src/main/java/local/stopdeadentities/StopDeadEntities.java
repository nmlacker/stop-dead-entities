package local.stopdeadentities;

import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StopDeadEntities implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("stopdeadentities");
    /** The server removes a normal corpse after this many ticks, so a fade has to end by then. */
    private static final int CORPSE_TICKS = LivingEntity.DEATH_DURATION;

    @Override
    public void onInitializeClient() {
        Config.get();
    }

    /** True for a dying entity that the mod is allowed to change. */
    public static boolean handles(Entity entity) {
        if (entity instanceof EnderDragonPart part) entity = part.parentMob;
        if (!(entity instanceof LivingEntity living) || !living.isDeadOrDying()) return false;
        Config config = Config.get();
        if (!config.enabled) return false;
        boolean listed = config.entityList.contains(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString());
        // A whitelist is a complete choice, so the player and boss switches only narrow the blacklist.
        if (config.entityListMode == Config.ListMode.WHITELIST) return listed;
        if (living instanceof Player && !config.affectPlayers) return false;
        if ((living instanceof EnderDragon || living instanceof WitherBoss) && !config.affectBosses) return false;
        return !listed;
    }

    /** Wraps the crosshair's entity filter so that it skips corpses. */
    public static Predicate<Entity> skipCorpses(Predicate<Entity> original) {
        if (!Config.get().enabled || !Config.get().clickThrough) return original;
        return entity -> original.test(entity) && !handles(entity);
    }

    /** Opacity from 1 (untouched) to 0 (hidden). */
    public static float opacity(LivingEntity entity, float partialTick) {
        if (!handles(entity)) return 1;
        Config config = Config.get();
        return switch (config.visual) {
            case VANILLA -> 1;
            case INSTANT -> 0;
            case FADE -> {
                float age = Math.max(0, entity.deathTime + partialTick - 1);
                int duration = Math.min(config.fadeDurationTicks, CORPSE_TICKS - config.fadeDelayTicks);
                float t = Mth.clamp((age - config.fadeDelayTicks) / duration, 0, 1);
                yield 1 - switch (config.fadeCurve) {
                    case LINEAR -> t;
                    case FAST_START -> 1 - (1 - t) * (1 - t);
                    case SLOW_START -> t * t;
                };
            }
        };
    }
}
