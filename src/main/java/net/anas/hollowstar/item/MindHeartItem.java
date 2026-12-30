package net.anas.hollowstar.item;

import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What beat inside the star. No parasite touches whoever holds it, and it still beats. It can also be given back to the sky. */
public class MindHeartItem extends Item {
    private static final int COOLDOWN = 12 * 20;
    private static final double REACH = 9;
    private static final float DAMAGE = 18;

    public MindHeartItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeld(LivingEntity holder) {
        return holder.getMainHandItem().is(ModItems.HIVE_MIND_HEART) || holder.getOffhandItem().is(ModItems.HIVE_MIND_HEART);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack heart = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && Descent.isOver(level)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STAR_CALL, SoundSource.AMBIENT, 4, 1);
            server.sendParticles(ModParticles.SHADE, player.getX(), player.getY() + 6, player.getZ(), 120, 0.3, 6, 0.3, 0.02);
            heart.consume(1, player);
            Outbreak.enter(server.getServer(), Phase.VISITOR);
            return InteractionResult.SUCCESS;
        }
        player.getCooldowns().addCooldown(heart, COOLDOWN);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HIVE_BEAT, SoundSource.PLAYERS, 3, 0.7F);
        for (int i = 0; i < 90; i++) {
            double angle = Math.PI * 2 * i / 90, r = 1.5 + REACH * 0.8 * level.getRandom().nextDouble();
            server.sendParticles(i % 3 == 0 ? ModParticles.BLOOD : Infection.crumbs(), player.getX() + Math.cos(angle) * r, player.getY() + 0.2, player.getZ() + Math.sin(angle) * r, 1, 0.1, 0.2, 0.1, 0.05);
        }
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH, 4, REACH), mob -> mob != player && mob.isAlive() && (mob instanceof Enemy || Infection.isParasite(mob)))) {
            if (other.distanceTo(player) > REACH) {
                continue;
            }
            other.hurtServer(server, level.damageSources().playerAttack(player), DAMAGE);
            double hold = 1 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            Vec3 way = other.position().subtract(player.position()).multiply(1, 0, 1);
            Vec3 push = (way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(1.6 * hold);
            other.setDeltaMovement(push.x, 0.5 * hold, push.z);
            other.needsSync = true;
        }
        return InteractionResult.SUCCESS;
    }
}
