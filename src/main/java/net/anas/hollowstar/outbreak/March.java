package net.anas.hollowstar.outbreak;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;

/**
 * Where a parasite of a pack is going. It does not wait until it sees somebody.
 *
 * @param to a place, or nothing to follow the nearest player
 */
public record March(Optional<BlockPos> to) {
    public static final Codec<March> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.optionalFieldOf("to").forGetter(March::to)).apply(i, March::new));

    /** A pack smells people from this far. */
    public static final double SCENT = 112;
    /** With nobody around for this far a pack falls apart. */
    private static final double FORGOTTEN = 144;
    private static final int LOOK = 100;
    /** This close to the place the pack scatters and goes from house to house. */
    private static final double THERE = 28;
    private static final double HOUSES = 40;

    public static final March AT_PLAYERS = new March(Optional.empty());

    public static March at(BlockPos place) {
        return new March(Optional.of(place));
    }

    /** Called for every parasite on the server. Those that hunt in vain far away from everybody are gone. */
    public static void tick(ServerLevel level, Mob mob) {
        if (mob.tickCount % LOOK == 0 && mob.hasAttached(ModAttachments.MARCH) && !mob.isPersistenceRequired()
                && level.getNearestPlayer(mob, FORGOTTEN) == null && mob.getTarget() == null) {
            mob.discard();
        }
    }

    /** @param near how close it has to get */
    public record Goal(Vec3 point, double near) {
        private static final double PLACE = 5;
        private static final double PERSON = 1.5;
    }

    /** What it is heading for, or null if it has nothing to look for. */
    public static @Nullable Goal goal(Mob mob) {
        March march = mob.getAttached(ModAttachments.MARCH);
        if (march == null) {
            return null;
        }
        if (march.to.isPresent()) {
            Vec3 place = Vec3.atBottomCenterOf(march.to.get());
            LivingEntity somebody = mob.distanceToSqr(place) < THERE * THERE ? behindWalls(mob) : null;
            return somebody == null ? new Goal(place, Goal.PLACE) : new Goal(somebody.position(), Goal.PERSON);
        }
        Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), SCENT, other -> other instanceof LivingEntity living && living.isAlive() && living.canBeSeenAsEnemy());
        return player == null ? null : new Goal(player.position(), Goal.PERSON);
    }

    /** Whoever hides in a house can still be smelled from the street. */
    private static @Nullable LivingEntity behindWalls(Mob mob) {
        return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(HOUSES, 12, HOUSES), other -> (other instanceof AbstractVillager || other instanceof Player) && Infection.isPrey(mob, other))
                .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }
}
