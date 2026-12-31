package net.anas.hollowstar.outbreak;

import net.anas.hollowstar.ModComponents;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.fire.FlamethrowerItem;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.taint.Creep;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a village defends itself. Whoever sees a parasite first runs to the bell. The game itself sends everybody who hears
 * it into a house; one in four takes a flamethrower instead, and a cleric goes to those that a larva got into. For infected
 * ground nobody rings, it is only burned, from the side that is still healthy: whoever stands on it is taken as well.
 */
public final class Watch {
    /** Blocks. As far as they see, and as far as a bell is heard. */
    private static final int NEAR = 32;
    /** Those that are far below or above are no danger to a village. */
    private static final int LEVELS = 8;
    private static final int BELLS = 48;
    private static final double RINGS = 4;
    private static final int LOOK = 20;
    private static final int PEOPLE_PER_GUARD = 4;
    private static final int BURNS = 6;
    /** On the way to a parasite only the ground in front of their feet is burned. */
    private static final int CLEARS = 2;
    private static final double TREATS = 2.5;
    private static final int GROUND = 12;
    /** Those who already have a flamethrower look further, but not that far away from where they belong. */
    private static final int GUARDED = 24;
    private static final int AWAY = 48;
    /** Ground on a hill or up a tree is burned from this many blocks away. */
    private static final int BESIDE = 4;
    /** What a cleric begins with. Only players bring more. */
    public static final int SERUM = 3;
    /** As fast as villagers run from a zombie. */
    private static final float RUNS = 0.75F;

    /** The bell that somebody is on their way to, or the ground that a guard burns. */
    private static final Map<Villager, BlockPos> ERRANDS = new WeakHashMap<>();

    private Watch() {
    }

    public static boolean isGuard(Villager villager) {
        return villager.getMainHandItem().is(ModItems.FLAMETHROWER);
    }

    public static boolean isHealer(Villager villager) {
        return villager.getVillagerData().profession().is(VillagerProfession.CLERIC) && !villager.isBaby();
    }

    public static int serum(Villager healer) {
        return healer.getAttachedOrElse(ModAttachments.SERUM, SERUM);
    }

    /** Called for every villager on the server, after it has made up its own mind. */
    public static void tick(ServerLevel level, Villager villager) {
        if (Infection.isParasite(villager) || Infection.isHelpless(villager)) {
            if (isGuard(villager) || villager.getMainHandItem().is(ModItems.CURATIVE_SERUM)) {
                rest(villager);
            }
            return;
        }
        if ((villager.tickCount + villager.getId()) % LOOK == 0) {
            look(level, villager);
        }
        if (villager.isTrading()) {
            villager.stopUsingItem();
        } else if (isGuard(villager)) {
            guard(level, villager);
        } else if (villager.getTarget() instanceof Mob patient) {
            heal(level, villager, patient);
        } else if (ERRANDS.get(villager) instanceof BlockPos bell) {
            ring(level, villager, bell);
        }
    }

    // ------------------------------------------------------------ once per second

    private static void look(ServerLevel level, Villager villager) {
        List<Mob> foes = level.getEntitiesOfClass(Mob.class, villager.getBoundingBox().inflate(NEAR, LEVELS, NEAR),
                mob -> mob.isAlive() && Infection.isParasite(mob) && !(mob instanceof HiveHeart) && !mob.isInWater());
        List<Villager> people = level.getEntitiesOfClass(Villager.class, villager.getBoundingBox().inflate(NEAR, LEVELS, NEAR), other -> other.isAlive() && !Infection.isParasite(other));
        boolean alarm = hears(villager);
        if (alarm && !foes.isEmpty()) { // nobody comes out while one of them is still there
            people.forEach(other -> other.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, level.getGameTime()));
        }
        if (isGuard(villager)) {
            villager.setTarget(foes.stream().min(Comparator.comparingDouble(villager::distanceToSqr)).orElse(null));
            boolean busy = ERRANDS.containsKey(villager);
            if (villager.getTarget() == null && (!busy || level.getRandom().nextInt(10) == 0)) { // or it would stand in front of a wall forever
                BlockPos from = villager.blockPosition();
                if (busy || level.getRandom().nextBoolean()) { // what is closest may be out of reach
                    from = from.offset(level.getRandom().nextInt(2 * GUARDED + 1) - GUARDED, 0, level.getRandom().nextInt(2 * GUARDED + 1) - GUARDED);
                }
                BlockPos ground = ground(level, villager, from, GUARDED);
                if (ground != null) {
                    ERRANDS.put(villager, ground);
                } else if (!busy && level.getRandom().nextInt(20) == 0) {
                    rest(villager);
                }
            }
            return;
        }
        if (villager.isTrading()) {
            return;
        }
        if (alarm && !foes.isEmpty()) {
            hide(level, villager);
        }
        if (villager.isBaby()) {
            return;
        }
        if (isHealer(villager)) {
            if (serum(villager) > 0) {
                level.getEntitiesOfClass(Mob.class, villager.getBoundingBox().inflate(NEAR, LEVELS, NEAR), mob -> (mob instanceof AbstractVillager || mob instanceof IronGolem) && Infection.isSick(mob)).stream()
                        .min(Comparator.comparingDouble(villager::distanceToSqr)).ifPresent(patient -> {
                            villager.setTarget(patient);
                            hold(villager, new ItemStack(ModItems.CURATIVE_SERUM));
                        });
            }
        } else if (alarm && !foes.isEmpty() ? people.stream().filter(Watch::isGuard).count() * PEOPLE_PER_GUARD < people.size()
                : level.getRandom().nextInt(3) == 0 && people.stream().noneMatch(other -> isGuard(other) && other.closerThan(villager, GROUND)) && ground(level, villager, villager.blockPosition(), GROUND) != null) {
            hold(villager, new ItemStack(ModItems.FLAMETHROWER));
            return;
        }
        if (Taint.stage(level, villager.getOnPos()) > 0) {
            stepOff(level, villager);
        }
        if (!alarm && !villager.isSleeping() && foes.stream().anyMatch(villager::hasLineOfSight) && people.stream().noneMatch(other -> !isGuard(other) && ERRANDS.containsKey(other))) {
            level.getPoiManager().findClosest(type -> type.is(PoiTypes.MEETING), villager.blockPosition(), BELLS, PoiManager.Occupancy.ANY)
                    .ifPresent(bell -> ERRANDS.put(villager, bell));
        }
    }

    /** The game waits until they are where they were going, and looks for a bed no further than 32 blocks away. */
    private static void hide(ServerLevel level, Villager villager) {
        Brain<?> brain = villager.getBrain();
        BlockPos bed = brain.getMemory(MemoryModuleType.HIDING_PLACE).map(GlobalPos::pos)
                .or(() -> level.getPoiManager().findClosest(type -> type.is(PoiTypes.HOME), villager.blockPosition(), BELLS, PoiManager.Occupancy.ANY)).orElse(null);
        if (bed != null) {
            brain.setMemory(MemoryModuleType.HIDING_PLACE, GlobalPos.of(level.dimension(), bed));
            if (!bed.closerToCenterThan(villager.position(), 2)) {
                go(villager, bed, 2);
            }
        }
    }

    /** The closest infected ground that this one can walk to. */
    private static @Nullable BlockPos ground(ServerLevel level, Villager villager, BlockPos from, int reach) {
        Brain<?> brain = villager.getBrain();
        BlockPos post = brain.getMemory(MemoryModuleType.JOB_SITE).or(() -> brain.getMemory(MemoryModuleType.MEETING_POINT)).map(GlobalPos::pos).orElse(villager.blockPosition());
        BlockPos ground = Taint.closest(level, from, reach, LEVELS, pos -> pos.closerThan(post, AWAY) && Creep.isOpen(level, pos));
        Path way = ground == null ? null : villager.getNavigation().createPath(ground, BESIDE);
        return way != null && way.canReach() ? ground : null;
    }

    private static void stepOff(ServerLevel level, Villager villager) {
        for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(villager.blockPosition(), GROUND, 2, GROUND)) {
            if (Taint.stage(level, pos.below()) == 0 && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    && isEmpty(level, pos) && isEmpty(level, pos.above()) && level.getFluidState(pos).isEmpty()) {
                go(villager, pos.immutable(), 0);
                return;
            }
        }
    }

    // ------------------------------------------------------------ every tick

    /** shortcut: a bell that nobody can walk to is never rung, give up on it if players build such villages. */
    private static void ring(ServerLevel level, Villager villager, BlockPos bell) {
        if (hears(villager) || !(level.getBlockState(bell).getBlock() instanceof BellBlock block)) {
            ERRANDS.remove(villager);
        } else if (bell.closerToCenterThan(villager.position(), RINGS)) {
            block.attemptToRing(villager, level, bell, null);
            ERRANDS.remove(villager);
        } else {
            go(villager, bell, 2);
        }
    }

    private static void guard(ServerLevel level, Villager villager) {
        LivingEntity foe = villager.getTarget() instanceof Mob mob && mob.isAlive() ? mob : null;
        boolean hits = foe != null && foe.getBoundingBox().distanceToSqr(villager.getEyePosition()) <= BURNS * BURNS && villager.hasLineOfSight(foe);
        int reach = foe == null ? BURNS : hits ? 0 : CLEARS; // what is below their own feet comes before everything else
        BlockPos ground = ERRANDS.get(villager);
        boolean burned = ground != null && Taint.stage(level, ground) == 0;
        if (burned) {
            ERRANDS.remove(villager);
            ground = null;
        }
        if ((burned || villager.tickCount % 5 == 0) && !burns(level, villager, ground, reach)) {
            BlockPos next = Taint.closest(level, villager.blockPosition(), reach, Math.max(1, reach), pos -> burns(level, villager, pos, reach));
            if (next != null) {
                ERRANDS.put(villager, next);
                ground = next;
            }
        }
        boolean cleans = burns(level, villager, ground, reach);
        if (!cleans && !hits) {
            villager.stopUsingItem();
            if (foe != null || ground != null) {
                go(villager, foe != null ? foe.blockPosition() : ground, 2);
            }
            return;
        }
        go(villager, villager.blockPosition(), 1); // here it stands
        villager.lookAt(EntityAnchorArgument.Anchor.EYES, cleans ? aim(level, villager, ground) : foe.getBoundingBox().getCenter());
        ItemStack flamethrower = villager.getMainHandItem();
        if (FlamethrowerItem.fuel(flamethrower) == 0) {
            flamethrower.set(ModComponents.FUEL, FlamethrowerItem.FULL);
            level.playSound(null, villager.blockPosition(), ModSounds.RELOAD, SoundSource.NEUTRAL, 1, 1);
        } else if (!villager.isUsingItem()) {
            villager.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    private static boolean burns(ServerLevel level, Villager villager, @Nullable BlockPos ground, int reach) {
        return ground != null && Math.max(Math.abs(ground.getX() - villager.getBlockX()), Math.abs(ground.getZ() - villager.getBlockZ())) <= reach
                && aim(level, villager, ground) instanceof Vec3 aim && aim.closerThan(villager.getEyePosition(), BURNS);
    }

    /** Where fire has to go to burn this block: on top of it if there is room, to the roots of plants, or to what is closest of it. Null if something is in the way. */
    public static @Nullable Vec3 aim(ServerLevel level, Villager villager, BlockPos pos) {
        Vec3 eye = villager.getEyePosition();
        Vec3 middle = isEmpty(level, pos) && level.getFluidState(pos).isEmpty() ? Vec3.atBottomCenterOf(pos) : isEmpty(level, pos.above()) ? Vec3.atBottomCenterOf(pos.above()) : Vec3.atCenterOf(pos);
        Vec3 nearest = new Vec3(Math.clamp(eye.x, pos.getX(), pos.getX() + 1), Math.clamp(eye.y, pos.getY(), pos.getY() + 1), Math.clamp(eye.z, pos.getZ(), pos.getZ() + 1));
        for (Vec3 aim : List.of(middle, nearest)) {
            BlockHitResult hit = level.clip(new ClipContext(eye, eye.lerp(aim, 0.98), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, villager));
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos)) {
                return aim;
            }
        }
        return null;
    }

    private static boolean isEmpty(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void heal(ServerLevel level, Villager healer, Mob patient) {
        if (!patient.isAlive() || !Infection.isSick(patient) || serum(healer) <= 0) {
            rest(healer);
        } else if (healer.closerThan(patient, TREATS)) {
            Infection.treat(patient);
            healer.setAttached(ModAttachments.SERUM, serum(healer) - 1);
            rest(healer);
        } else {
            go(healer, patient.blockPosition(), 1);
        }
    }

    // ------------------------------------------------------------

    private static boolean hears(Villager villager) {
        return villager.getBrain().hasMemoryValue(MemoryModuleType.HEARD_BELL_TIME);
    }

    /** The game walks to one place at a time and does not take another one while there is one. */
    private static void go(Villager villager, BlockPos to, int close) {
        if (villager.isSleeping()) {
            villager.stopSleeping();
        }
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, RUNS, close));
    }

    private static void hold(Villager villager, ItemStack item) {
        villager.setItemSlot(EquipmentSlot.MAINHAND, item);
        villager.setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    private static void rest(Villager villager) {
        villager.stopUsingItem();
        villager.setTarget(null);
        hold(villager, ItemStack.EMPTY);
        ERRANDS.remove(villager);
    }
}
