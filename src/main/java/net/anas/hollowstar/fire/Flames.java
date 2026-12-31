package net.anas.hollowstar.fire;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** What comes out of a flamethrower. */
final class Flames {
    static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, HollowStar.id("flame"));

    private static final double REACH = 7.5;
    /** How much wider the cone gets with every block. */
    private static final double SPREAD = 0.2;
    private static final float HURTS = 3.5F;
    private static final float HURTS_PARASITES = 7;
    private static final int RAYS = 3;
    /** So far down and up guards burn it out, or it would come back from there. */
    private static final int ROOTS = 10;

    /** When somebody last burned the infection out of a block. For so many ticks after that nothing around it catches fire. */
    private static final Map<LivingEntity, Long> CLEANING = new WeakHashMap<>();
    private static final int CAREFUL = 60;

    private Flames() {
    }

    /** Everything in the cone in front of somebody. */
    static void spray(ServerLevel level, LivingEntity user) {
        Vec3 eye = user.getEyePosition();
        Vec3 look = user.getLookAngle();
        DamageSource fire = level.damageSources().source(DAMAGE, user);
        for (Entity other : level.getEntities(user, new AABB(eye, eye.add(look.scale(REACH))).inflate(2), other -> other.isAlive() && (other instanceof LivingEntity || other instanceof Carcass) && !other.isSpectator())) {
            Vec3 way = other.getBoundingBox().getCenter().subtract(eye);
            double along = Math.clamp(way.dot(look), 0, REACH);
            double beside = other.getBoundingBox().distanceToSqr(eye.add(look.scale(along)));
            double wide = 0.3 + SPREAD * along;
            if (beside > wide * wide || way.dot(look) < -0.2 || !reaches(level, user, eye, other)) {
                continue;
            }
            if (other instanceof LivingEntity victim) {
                if (!(user instanceof Player) && !Infection.isParasite(victim)) {
                    continue; // villagers look out for each other
                }
                if (victim.hurtServer(level, fire, Infection.isParasite(victim) ? HURTS_PARASITES : HURTS) || !victim.fireImmune()) {
                    victim.igniteForSeconds(5);
                }
            } else {
                other.igniteForSeconds(6);
            }
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < RAYS; i++) {
            BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(stray(look, random, 0.13).scale(REACH)),
                    user instanceof Player ? ClipContext.Block.OUTLINE : ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, user)); // a guard cannot aim between blades of grass
            if (hit.getType() == HitResult.Type.BLOCK) {
                touch(level, user, hit, random);
            }
        }
        if (user.tickCount % 20 == 0) {
            user.gameEvent(GameEvent.ITEM_INTERACT_START);
        }
    }

    /** Large ones are hit even if their middle is behind something. */
    private static boolean reaches(ServerLevel level, LivingEntity user, Vec3 eye, Entity other) {
        AABB box = other.getBoundingBox();
        Vec3 nearest = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY), Math.clamp(eye.z, box.minZ, box.maxZ));
        return isClear(level, user, eye, nearest) || isClear(level, user, eye, box.getCenter());
    }

    private static boolean isClear(ServerLevel level, LivingEntity user, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getType() == HitResult.Type.MISS;
    }

    private static void touch(ServerLevel level, LivingEntity user, BlockHitResult hit, RandomSource random) {
        BlockPos pos = hit.getBlockPos();
        if (user instanceof Player player && (!level.mayInteract(player, pos) || !player.mayBuild())) {
            return;
        }
        if (!(user instanceof Player) && (Taint.burn(level, pos, random.nextInt(3) == 0) || Taint.burn(level, pos.above(), false))) {
            BlockPos.betweenClosed(pos.offset(-1, -ROOTS, -1), pos.offset(1, ROOTS, 1)).forEach(root -> Taint.set(level, root, 0));
            return;
        }
        if (!level.getFluidState(pos).isEmpty()) {
            level.sendParticles(ParticleTypes.CLOUD, hit.getLocation().x, hit.getLocation().y + 0.1, hit.getLocation().z, 1, 0.1, 0.05, 0.1, 0.02);
            return;
        }
        if (HiveBlocks.burn(level, pos, false)) {
            return;
        }
        if (Taint.burn(level, pos, random.nextInt(3) == 0)) { // only what grows in it burns, or nobody could save a wooden house
            for (int i = 0; i < 3; i++) {
                Taint.burn(level, pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1), false);
            }
            CLEANING.put(user, level.getGameTime());
            return;
        }
        if (!(user instanceof Player) || level.getGameTime() - CLEANING.getOrDefault(user, -2L * CAREFUL) < CAREFUL) {
            return;
        }
        BlockPos beside = pos.relative(hit.getDirection());
        if (random.nextInt(9) == 0 && BaseFireBlock.canBePlacedAt(level, beside, hit.getDirection())) {
            level.setBlockAndUpdate(beside, BaseFireBlock.getState(level, beside));
        }
    }

    static Vec3 stray(Vec3 way, RandomSource random, double by) {
        return way.add(random.nextGaussian() * by, random.nextGaussian() * by, random.nextGaussian() * by).normalize();
    }

    /** What everybody sees of it. Runs on the client. */
    static void show(Level level, LivingEntity user, boolean left) {
        RandomSource random = level.getRandom();
        Vec3 look = user.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(left ? -0.3 : 0.3);
        Vec3 nozzle = user.getEyePosition().add(look.scale(1.15)).add(side).add(0, -0.3, 0);
        Vec3 aim = user.getEyePosition().add(look.scale(REACH)).subtract(nozzle).normalize();
        Vec3 drift = user.getKnownMovement().multiply(0.6, 0.2, 0.6);
        for (int i = 0; i < 5; i++) {
            Vec3 way = stray(aim, random, 0.085).scale(0.62 + 0.24 * random.nextDouble()).add(drift);
            Vec3 at = nozzle.add(aim.scale(0.5 * random.nextDouble()));
            level.addParticle(ModParticles.FLAME, at.x, at.y, at.z, way.x, way.y, way.z);
        }
    }
}
