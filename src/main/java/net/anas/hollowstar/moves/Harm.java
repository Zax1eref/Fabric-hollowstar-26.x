package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Damage by things that a parasite has thrown or left behind. It counts as damage by the parasite, so it infects. */
public final class Harm {
    private Harm() {
    }

    public static List<LivingEntity> around(ServerLevel level, @Nullable Mob owner, Vec3 at, double reach) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach),
                other -> owner != null && Infection.isPrey(owner, other) && other.getBoundingBox().distanceToSqr(at) <= reach * reach);
    }

    public static boolean hurt(ServerLevel level, LivingEntity victim, Entity by, @Nullable Mob owner, float damage) {
        return victim.hurtServer(level, level.damageSources().mobProjectile(by, owner), damage);
    }

    /** Players move on their own computer, so they have to be told. */
    public static void fling(LivingEntity victim, Vec3 speed) {
        double hold = 1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        victim.setDeltaMovement(victim.getDeltaMovement().scale(0.4).add(speed.scale(hold)));
        victim.needsSync = true;
        victim.syncVelocity = true;
    }

    /** An explosion that leaves the blocks alone. */
    public static void blast(ServerLevel level, Entity by, @Nullable Mob owner, Vec3 at, double reach, float damage) {
        level.sendParticles(ModParticles.SHADE, at.x, at.y + 0.3, at.z, (int) (9 * reach), reach * 0.3, reach * 0.2, reach * 0.3, 0.12);
        level.sendParticles(ModParticles.BLOOD, at.x, at.y + 0.3, at.z, (int) (10 * reach), reach * 0.2, reach * 0.2, reach * 0.2, 0.3);
        level.playSound(null, at.x, at.y, at.z, ModSounds.BLAST, by.getSoundSource(), 1.3F, 0.9F + level.getRandom().nextFloat() * 0.3F);
        for (LivingEntity victim : around(level, owner, at, reach)) {
            double close = 1 - 0.7 * Math.min(1, Math.sqrt(victim.getBoundingBox().distanceToSqr(at)) / reach);
            if (hurt(level, victim, by, owner, (float) (damage * close))) {
                fling(victim, Act.flat(victim.position().subtract(at)).scale(0.8 * close).add(0, 0.45 * close, 0));
            }
        }
    }
}
