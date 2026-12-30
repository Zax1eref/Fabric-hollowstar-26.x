package net.anas.hollowstar.fire;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The cloud of fire that a purge grenade leaves for a few seconds. It is made for parasites: healthy bodies only cough in it. */
public class Inferno extends Entity {
    private static final double REACH = 4.6;
    private static final int LASTS = 120;
    private static final int BEAT = 10;
    private static final int GROWS = 8;
    private static final float HURTS = 6;
    /** Every half second burns this much out of a sick player, and it costs health. */
    private static final float CLEANS = 1.5F;

    private @Nullable Entity thrower;
    private @Nullable List<BlockPos> flesh;

    public Inferno(EntityType<? extends Inferno> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static void begin(ServerLevel level, Vec3 at, @Nullable Entity thrower) {
        Inferno inferno = ModEntities.INFERNO.create(level, EntitySpawnReason.TRIGGERED);
        inferno.thrower = thrower;
        inferno.setPos(at);
        level.addFreshEntity(inferno);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
    }

    @Override
    public void tick() {
        super.tick();
        int age = this.tickCount;
        double reach = REACH * Math.min(1, 0.35 + 0.65 * age / GROWS);
        if (!(this.level() instanceof ServerLevel level)) {
            this.show(age, reach);
            return;
        }
        if (age > LASTS) {
            this.discard();
            return;
        }
        if (age % 24 == 2 && age < LASTS - 20) {
            this.playSound(ModSounds.INFERNO, 1.4F, 0.95F + 0.1F * this.random.nextFloat());
        }
        this.eat(level, reach);
        if (age % BEAT == 3) {
            this.purge(level, reach);
        }
    }

    /** From the middle outwards. */
    private void eat(ServerLevel level, double reach) {
        if (this.flesh == null) {
            this.flesh = new ArrayList<>();
            BlockPos.betweenClosedStream(new AABB(this.position(), this.position()).inflate(REACH)).filter(pos -> pos.distToCenterSqr(this.position()) < REACH * REACH).forEach(pos -> this.flesh.add(pos.immutable()));
            this.flesh.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(this.position())));
        }
        for (int i = 0; i < 5; i++) {
            BlockPos pos = this.flesh.get(Math.min(this.flesh.size() - 1, (int) (this.flesh.size() * Math.pow(this.random.nextDouble(), Math.max(0.5, 2 - this.tickCount / 40.0)))));
            HiveBlocks.burn(level, pos, !level.getBlockState(pos).is(HiveBlocks.HIVE_KNOT) || this.random.nextInt(4) == 0);
        }
    }

    private void purge(ServerLevel level, double reach) {
        for (BlockPos pos : this.flesh) {
            if (pos.distToCenterSqr(this.position()) < reach * reach) {
                Taint.burn(level, pos, this.random.nextInt(40) == 0);
            }
        }
        DamageSource fire = level.damageSources().source(Flames.DAMAGE, this, this.thrower);
        for (Entity other : level.getEntities(this, new AABB(this.position(), this.position()).inflate(reach), other -> other.isAlive() && other.getBoundingBox().distanceToSqr(this.position()) < reach * reach)) {
            if (other instanceof Carcass) {
                other.igniteForSeconds(6);
            } else if (Infection.isLarva(other)) {
                ((LivingEntity) other).hurtServer(level, fire, 100);
            } else if (other instanceof LivingEntity parasite && Infection.isParasite(parasite)) {
                parasite.hurtServer(level, fire, HURTS);
                parasite.igniteForSeconds(6);
            } else if (other instanceof Mob mob) {
                Infection.cure(mob);
            } else if (other instanceof ServerPlayer player && PlayerInfection.get(player) > 0 && !player.isCreative()) {
                PlayerInfection.set(player, PlayerInfection.get(player) - CLEANS);
                player.hurtServer(level, level.damageSources().source(Flames.DAMAGE), 1);
            }
        }
    }

    private void show(int age, double reach) {
        int amount = age < GROWS ? 26 : age < LASTS - 25 ? 11 : age < LASTS ? 4 : 0;
        for (int i = 0; i < amount; i++) {
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double r = reach * Math.sqrt(this.random.nextDouble());
            double up = (reach - r) * 0.5 * this.random.nextDouble();
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            double out = age < GROWS ? 0.24 : 0.02;
            this.level().addParticle(ModParticles.FLAME, this.getX() + x * r, this.getY() + 0.15 + up, this.getZ() + z * r, x * out, 0.06 + 0.1 * this.random.nextDouble(), z * out);
        }
        if (age % 3 == 0) {
            this.level().addParticle(ModParticles.SHADE, this.getX() + (this.random.nextDouble() - 0.5) * reach, this.getY() + 1.5 + this.random.nextDouble() * 1.5, this.getZ() + (this.random.nextDouble() - 0.5) * reach, 0, 0.09, 0);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
