package net.anas.hollowstar.infection;

import net.anas.hollowstar.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** You hear that they are near before you see them. */
final class Dread {
    private static final int EVERY = 100;
    private static final double RANGE = 40;

    private Dread() {
    }

    static void tick(ServerPlayer player) {
        if (player.tickCount % EVERY != 0 || !player.isAlive() || player.isSpectator()) {
            return;
        }
        List<Mob> near = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE, 24, RANGE), mob -> Infection.isParasite(mob) && !Infection.isLarva(mob));
        if (near.isEmpty() || player.getRandom().nextInt(Math.max(5, 13 - near.size())) != 0) {
            return;
        }
        Mob one = near.get(player.getRandom().nextInt(near.size()));
        Vec3 way = one.getEyePosition().subtract(player.getEyePosition());
        boolean seen = player.hasLineOfSight(one) && way.normalize().dot(player.getLookAngle()) > 0.4;
        if (!seen) { // it knows that you do not see it
            PlayerInfection.hear(player, player.getRandom().nextInt(3) == 0 ? ModSounds.FAR : ModSounds.DREAD, way.normalize().scale(Math.min(way.length(), 9)), 0.8F, 0.92F + player.getRandom().nextFloat() * 0.16F);
        }
    }
}
