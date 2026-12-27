package local.stopdeadentities;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.phys.AABB;

/** A sound that belongs to a mob, and fades out when that mob dies. */
public final class MobSound extends AbstractTickableSoundInstance {
    private static final double SEARCH = 2;

    private final LivingEntity entity;
    private final float startVolume;
    private final float startPitch;
    private int fadedTicks;

    public MobSound(SoundEvent event, SoundSource source, float volume, float pitch, LivingEntity entity, long seed) {
        super(event, source, RandomSource.create(seed));
        this.volume = this.startVolume = volume;
        this.pitch = this.startPitch = pitch;
        this.entity = entity;
        follow();
    }

    public static boolean active() {
        Config config = Config.get();
        return config.enabled && config.fadeSounds;
    }

    /** Whether a sound played on this entity should fade with it. Death sounds are meant to outlive the mob. */
    public static boolean canBind(Entity entity, SoundEvent event) {
        return active() && entity instanceof LivingEntity living && !living.isDeadOrDying() && !isDeathSound(event);
    }

    private static boolean isDeathSound(SoundEvent event) {
        return event.location().getPath().contains("death");
    }

    /** The server sends most mob sounds as a bare position, so find the mob of the right type standing there. */
    public static LivingEntity findOwner(ClientLevel level, double x, double y, double z, SoundEvent event) {
        Identifier id = event.location();
        String[] parts = id.getPath().split("\\.");
        if (parts.length < 3 || isDeathSound(event)) return null;
        boolean crossbow = parts[0].equals("item") && parts[1].equals("crossbow");
        if (!crossbow && !parts[0].equals("entity")) return null;

        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, new AABB(x, y, z, x, y, z).inflate(SEARCH))) {
            if (mob.isDeadOrDying()) continue;
            Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
            boolean matches = crossbow ? mob instanceof CrossbowAttackMob
                : type.getNamespace().equals(id.getNamespace())
                    && (parts[1].equals(type.getPath()) || parts[1].startsWith(type.getPath() + "_"));
            double distance = mob.distanceToSqr(x, y, z);
            if (matches && distance < bestDistance) {
                best = mob;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void follow() {
        x = entity.getX();
        y = entity.getY();
        z = entity.getZ();
    }

    @Override
    public boolean canPlaySound() {
        return !entity.isSilent();
    }

    @Override
    public void tick() {
        if (fadedTicks == 0 && !entity.isRemoved() && !StopDeadEntities.handles(entity)) {
            follow();
            return;
        }
        int length = Config.get().soundFadeTicks;
        if (++fadedTicks >= length) {
            stop();
            return;
        }
        float left = 1 - (float) fadedTicks / length;
        volume = startVolume * left;
        if (Config.get().soundPitchDrop) pitch = startPitch * (0.5F + 0.5F * left);
    }
}
