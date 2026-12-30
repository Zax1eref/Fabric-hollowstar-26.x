package net.anas.hollowstar.fire;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A purge grenade in the air. */
public class PurgeGrenade extends ThrowableItemProjectile {
    public PurgeGrenade(EntityType<? extends PurgeGrenade> type, Level level) {
        super(type, level);
    }

    public PurgeGrenade(Level level, LivingEntity thrower, ItemStack item) {
        super(ModEntities.PURGE_GRENADE, thrower, level, item);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.PURGE_GRENADE;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.level().addParticle(ModParticles.SHADE, this.getX(), this.getY() + 0.2, this.getZ(), 0, 0.02, 0);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            Vec3 at = hit.getLocation().subtract(this.getDeltaMovement().normalize().scale(0.2));
            Inferno.begin(level, at, this.getOwner());
            level.playSound(null, at.x, at.y, at.z, ModSounds.GRENADE_BURST, SoundSource.PLAYERS, 2, 0.95F + 0.1F * this.random.nextFloat());
            this.discard();
        }
    }
}
