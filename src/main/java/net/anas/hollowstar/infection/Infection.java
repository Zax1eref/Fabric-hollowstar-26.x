package net.anas.hollowstar.infection;

import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.ai.HuntGoal;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.item.MindHeartItem;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.outbreak.Watch;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * The life of an infection: a larva gets in, the host turns, eats, spins a cocoon and comes out one stage higher.
 * <p>
 * A host with a body in {@link ParasiteKind} is replaced by a {@link Parasite}. Every other mob, including those of
 * other mods, stays what it is and gets a new mind, more strength and a skin that shows its stage.
 */
public final class Infection {
    public static final int TURNING_TICKS = 20 * 20;
    /** While a host turns, in ticks since the larva got in: when it has to be sick, when its legs give way, when something breaks out of it and when it is pulled up. */
    public static final int[] HEAVES = {62, 112, 160};
    public static final int FALLS = 200;
    public static final int[] PUSHES = {256, 288, 318, 344};
    public static final int RISES = 366;
    public static final int COCOON_TICKS = 10 * 20;
    /** As far as a taken body gets. Three of these can melt into one of the Hollow, see {@link Ascent}. */
    public static final int MAX_STAGE = 4;
    /** A cocoon cannot fight back and takes more damage. */
    public static final float COCOON_DAMAGE = 1.5F;

    /** Biomass that has to be eaten in total to reach stages 1 to 4. */
    private static final int[] BIOMASS = {0, 30, 80, 180};
    /** A moment that has always passed. */
    private static final long BORN = 0;
    private static final Identifier GROWTH = HollowStar.id("infection");
    private static final Identifier HARDENED = HollowStar.id("hardened");
    /** What a parasite asks of its legs at most while it looks for somebody, about 3.5 blocks per second. */
    private static final float WALKS = 0.28F;
    /** And as soon as it has found them, about 5.3 blocks per second: who walks is caught, who sprints just gets away. */
    private static final float RUNS = 0.345F;
    /** A larva has to be faster than what it wants to live in: about 10 blocks per second. What hops only pushes itself off once per leap and is not faster than others that way. */
    private static final float SCURRIES = 0.47F;
    /** Bees and parrots are carried through the air by so little that this makes 5 blocks per second. */
    private static final float FLUTTERS = 1.15F;
    /** Blocks. Villagers run from anything taken that is closer than this. */
    public static final float DREADED = 12;
    /** The most that the body of a parasite is seen to turn in one tick, in degrees. */
    public static final float TURN = 20;
    private static final double[] HASTE = {1.05, 1.1, 1.18, 1.22};
    /** The world clock one tick ago. */
    private static long clock = Long.MAX_VALUE;

    private Infection() {
    }

    // ------------------------------------------------------------ questions

    public static boolean isParasite(Entity entity) {
        return entity instanceof Parasite || entity instanceof HiveHeart || entity instanceof Apex || entity instanceof Brood || entity instanceof Chrysalis || entity instanceof HiveMind || entity.hasAttached(ModAttachments.STAGE);
    }

    /** 0 for anything that has not turned. */
    public static int stage(Entity entity) {
        return entity instanceof Parasite parasite ? parasite.stage() : entity instanceof Apex apex ? apex.stage() : entity instanceof Brood brood ? brood.strength() : entity instanceof HiveMind ? HiveMind.STRENGTH : entity.getAttachedOrElse(ModAttachments.STAGE, 0);
    }

    public static boolean isLarva(Entity entity) {
        return entity instanceof Parasite parasite && parasite.kind() == ParasiteKind.LARVA;
    }

    public static boolean isTurning(Entity entity) {
        return entity.hasAttached(ModAttachments.TURNS_AT);
    }

    /** Ticks since the larva got into a host that turns. */
    public static int turned(Entity host) {
        return TURNING_TICKS - (int) Math.clamp(host.getAttachedOrElse(ModAttachments.TURNS_AT, 0L) - host.level().getGameTime(), 0, TURNING_TICKS);
    }

    /** Whether it can't do anything: inside a cocoon, or on the ground while a larva takes it over. Bosses stay on their feet. */
    public static boolean isHelpless(Entity entity) {
        return isCocoon(entity) || isTurning(entity) && turned(entity) >= FALLS && entity instanceof Mob mob && !isBoss(mob);
    }

    public static int secondsToTurn(Entity entity) {
        Long turnsAt = entity.getAttached(ModAttachments.TURNS_AT);
        return turnsAt == null ? 0 : (int) Math.max(0, (turnsAt - entity.level().getGameTime() + 19) / 20);
    }

    public static boolean isCocoon(Entity entity) {
        return entity.hasAttached(ModAttachments.HATCHES_AT);
    }

    /** Whether a larva could take this body now. */
    public static boolean canTake(Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && !isParasite(mob) && !isTurning(mob) && !mob.isInvulnerable()
                && (!mob.is(ModTags.RESISTS_INFECTION) || isBoss(mob) && Outbreak.phase(mob.level()).reached(Phase.CATACLYSM));
    }

    /** Whether a parasite wants to kill this one. Hosts that are about to turn are left alone. */
    public static boolean isPrey(Mob hunter, LivingEntity other) {
        if (other == hunter || !other.isAlive() || isParasite(other) || isTurning(other) || !other.canBeSeenAsEnemy()) {
            return false;
        }
        if (other.hasEffect(ModEffects.KIN) || other instanceof Vex vex && vex.getOwner() == hunter) { // an evoker needs its own
            return false;
        }
        if (other instanceof Player) {
            return hunter.level().getDifficulty() != Difficulty.PEACEFUL && !MindHeartItem.isHeld(other); // creative players cannot be seen as enemies
        }
        if (!(other instanceof Mob) || other instanceof AmbientCreature && !Locomotion.flies(hunter)) {
            return false;
        }
        return !other.isInWater() || hunter.isInWater() || hunter instanceof Apex || Locomotion.swims(hunter);
    }

    /** The nearest prey that it sees, if that is clearly closer than what it hunts now, or it would run to and fro between two. */
    public static LivingEntity closest(Mob hunter, LivingEntity prey) {
        double near = hunter.distanceToSqr(prey) / 2;
        boolean people = prey instanceof Player && (hunter instanceof Apex || hunter instanceof HiveMind); // the great ones do not leave a player for a cow
        return hunter.level().getEntitiesOfClass(LivingEntity.class, hunter.getBoundingBox().inflate(Math.sqrt(near)),
                        other -> hunter.distanceToSqr(other) < near && (!people || other instanceof Player) && isPrey(hunter, other)).stream()
                .sorted(Comparator.comparingDouble(hunter::distanceToSqr)).filter(hunter.getSensing()::hasLineOfSight).findFirst().orElse(prey);
    }

    /** Whether it looks around for something closer in this tick. */
    public static boolean looksAround(Mob hunter) {
        return (hunter.tickCount + hunter.getId()) % 10 == 0;
    }

    // ------------------------------------------------------------ running

    /** The most that it asks of its legs now. */
    public static float fastest(Mob mob) {
        if ((mob instanceof Bee || mob instanceof Parrot) && !mob.onGround()) {
            return FLUTTERS;
        }
        return !hunts(mob) ? WALKS : isLarva(mob) || mob instanceof Rabbit || mob instanceof AbstractCubeMob ? SCURRIES : RUNS;
    }

    /** Those that think with a brain, such as piglins, forget their target every tick, so their goals are asked as well. */
    private static boolean hunts(Mob mob) {
        return mob.isAggressive() || mob.getTarget() != null
                || mob.getGoalSelector().getAvailableGoals().stream().anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof HuntGoal);
    }

    /** Whoever hunts runs, however slow its kind once was. What slows it down, such as a potion, still does. The small Hollow keep the pace they were made with. */
    public static float hurry(Mob mob, float speed) {
        AttributeInstance legs = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed <= 0 || legs == null || !(mob instanceof Parasite || mob.hasAttached(ModAttachments.STAGE)) || isBoss(mob) || mob.isInWater() || fastest(mob) == WALKS) {
            return speed;
        }
        return Math.max(speed, fastest(mob) * (float) Math.min(1, legs.getValue() / legs.getBaseValue()));
    }

    // ------------------------------------------------------------ getting in

    /** Something got in. It may sleep for days before the change starts, and the host can still be saved until it turns. */
    public static void infect(Mob host) {
        infect(host, host.level() instanceof ServerLevel level ? level.getGameRules().get(Outbreak.PACE).sleeps : 0);
    }

    public static void infect(Mob host, int sleeps) {
        if (canTake(host)) {
            host.setAttached(ModAttachments.TURNS_AT, host.level().getGameTime() + sleeps + TURNING_TICKS);
            sound(host, ModSounds.BURROW_IN, 0.85F);
        }
    }

    /**
     * A night slept through counts as a night, although the game time stands still for it.
     * shortcut: hosts in chunks that are not loaded miss that night, keep a day counter of our own if that ever matters.
     */
    static void skip(MinecraftServer server) {
        long now = server.overworld().getOverworldClockTime();
        long skipped = now - clock - 1;
        clock = now;
        if (skipped <= 0 || skipped > Outbreak.DAY) {
            return; // or the clock was changed by hand
        }
        for (ServerLevel level : server.getAllLevels()) {
            long earliest = level.getGameTime() + TURNING_TICKS;
            for (Entity entity : level.getAllEntities()) {
                long turnsAt = entity.getAttachedOrElse(ModAttachments.TURNS_AT, BORN);
                if (turnsAt > earliest) {
                    entity.setAttached(ModAttachments.TURNS_AT, Math.max(earliest, turnsAt - skipped));
                }
            }
        }
    }

    /** The next world has a clock of its own. */
    static void forget() {
        clock = Long.MAX_VALUE;
    }

    /** This one was taken before anybody saw it. It is a parasite from its first tick on. */
    public static void born(Mob host) {
        if (canTake(host)) {
            host.setAttached(ModAttachments.TURNS_AT, BORN);
        }
    }

    /** One that was never healthy, even if larvae cannot take its kind. */
    public static Mob unborn(EntityType<?> host, Level level) {
        Mob mob = (Mob) Objects.requireNonNull(host.create(level, new EntitySpawnRequest(EntitySpawnReason.COMMAND, true)));
        mob.setAttached(ModAttachments.TURNS_AT, BORN);
        mob.setAttached(ModAttachments.STAGE, 1);
        return mob;
    }

    /** Whoever asks for one with an egg or a command may say how far it has come. */
    public static void read(Mob mob, ValueInput input) {
        if (mob.getAttachedOrElse(ModAttachments.TURNS_AT, Long.MAX_VALUE) == BORN) {
            input.getInt("Stage").ifPresent(stage -> mob.setAttached(ModAttachments.STAGE, Mth.clamp(stage, 1, MAX_STAGE)));
        }
    }

    /** Kills whatever is growing in a host that has not turned yet, and any larva still digging in. */
    public static boolean cure(Mob host) {
        boolean cured = host.removeAttached(ModAttachments.TURNS_AT) != null;
        for (Entity rider : host.getPassengers()) {
            if (isLarva(rider) && host.level() instanceof ServerLevel level) {
                rider.kill(level);
                cured = true;
            }
        }
        return cured;
    }

    /** Whether a serum still helps: something is growing in it, or digging in. */
    public static boolean isSick(Mob host) {
        return isTurning(host) || host.getPassengers().stream().anyMatch(Infection::isLarva);
    }

    /** What a dose of serum does. */
    public static void treat(Mob host) {
        cure(host);
        host.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        particles(host, ModParticles.SHADE, 16);
        sound(host, ModSounds.CURED, 1);
    }

    /** The larva takes over. Returns the parasite, which may be a different entity than the host. */
    public static Mob turn(Mob host, int stage) {
        boolean stays = host.isPersistenceRequired() || !host.removeWhenFarAway(Double.MAX_VALUE);
        Mob taken = take(host, stage, stays);
        burst(taken, 40);
        sound(taken, ModSounds.TURN, 1);
        return taken;
    }

    /** The same without a sound, for those that come from somewhere else. They leave the world like any other monster. */
    public static Mob take(Mob host, int stage) {
        return take(host, stage, false);
    }

    private static Mob take(Mob host, int stage, boolean stays) {
        host.removeAttached(ModAttachments.TURNS_AT);
        host.ejectPassengers();
        host.stopRiding();
        if (host.isBaby()) {
            host.setBaby(false); // the parasite has no patience
        }
        Mob taken = host;
        ParasiteKind kind = host.isBaby() ? null : ParasiteKind.of(host.getType());
        if (kind != null) {
            EntityType<Parasite> type = ModEntities.PARASITES.get(kind);
            taken = host.convertTo(type, ConversionParams.single(host, true, false), body -> {
                body.setStage(stage);
                if (stays) {
                    body.setPersistenceRequired();
                }
            });
            if (taken == null) {
                return host;
            }
        } else {
            setStage(host, stage);
        }
        return taken;
    }

    // ------------------------------------------------------------ growing

    /** Sets the stage of something that has turned. It comes out fully healed. */
    public static void setStage(Mob mob, int stage) {
        if (mob instanceof HiveHeart heart) {
            heart.setAge(stage);
            return;
        }
        if (mob instanceof Apex apex) {
            apex.setStage(stage);
            return;
        }
        if (mob instanceof Brood brood) {
            brood.setStrength(stage);
            return;
        }
        if (mob instanceof Chrysalis || mob instanceof HiveMind) {
            return;
        }
        stage = Mth.clamp(stage, 1, MAX_STAGE);
        if (mob instanceof Parasite parasite) {
            parasite.setStage(stage);
            harden(mob);
            return;
        }
        mob.setAttached(ModAttachments.STAGE, stage);
        double power = ParasiteKind.power(stage);
        modify(mob, Attributes.MAX_HEALTH, power);
        modify(mob, Attributes.ATTACK_DAMAGE, power);
        if (!isBoss(mob)) {
            modify(mob, Attributes.SCALE, Bodies.growth(mob.getType(), stage));
            modify(mob, Attributes.MOVEMENT_SPEED, HASTE[stage - 1]);
            modify(mob, Attributes.FLYING_SPEED, HASTE[stage - 1]);
        }
        harden(mob);
        mob.setHealth(mob.getMaxHealth());
        TakenMind.replace(mob);
    }

    /** Stage 4 is the end of the way, so the later phases make it tougher instead. A wounded one stays as wounded as it was. */
    private static void harden(Mob mob) {
        Phase phase = Outbreak.phase(mob.level());
        if (mob instanceof Apex apex) {
            apex.harden(phase.strength());
            return;
        }
        if (isBoss(mob) || mob instanceof Brood || mob instanceof HiveMind) {
            return;
        }
        boolean last = stage(mob) == MAX_STAGE;
        float share = mob.getHealth() / mob.getMaxHealth();
        if (harden(mob, Attributes.MAX_HEALTH, last ? phase.toughness() : 1)) {
            mob.setHealth(share * mob.getMaxHealth());
        }
        harden(mob, Attributes.ATTACK_DAMAGE, last ? phase.strength() : 1);
    }

    private static boolean harden(Mob mob, Holder<Attribute> attribute, double factor) {
        AttributeInstance value = mob.getAttribute(attribute);
        AttributeModifier now = value == null ? null : value.getModifier(HARDENED);
        if (value == null || Math.abs((now == null ? 1 : 1 + now.amount()) - factor) < 0.001) {
            return false;
        }
        value.removeModifier(HARDENED);
        if (factor > 1) {
            value.addPermanentModifier(new AttributeModifier(HARDENED, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        return true;
    }

    /** How much larger than a healthy one it is. */
    public static double size(Mob mob) {
        AttributeModifier growth = mob.getAttributes().hasAttribute(Attributes.SCALE) ? mob.getAttribute(Attributes.SCALE).getModifier(GROWTH) : null;
        return growth == null ? 1 : 1 + growth.amount();
    }

    /** How hard it hits. Animals without a damage value hit as hard as their size suggests. */
    public static double strength(Mob mob) {
        return mob.getAttribute(Attributes.ATTACK_DAMAGE) != null
                ? Math.max(2, mob.getAttributeValue(Attributes.ATTACK_DAMAGE))
                : 1 + 0.45 * Math.sqrt(mob.getMaxHealth()) * Math.sqrt(Math.max(1, stage(mob)));
    }

    private static void modify(Mob mob, Holder<Attribute> attribute, double factor) {
        AttributeInstance value = mob.getAttribute(attribute);
        if (value != null) {
            value.addOrReplacePermanentModifier(new AttributeModifier(GROWTH, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Bosses keep their own way of fighting and do not go into cocoons. */
    public static boolean isBoss(Mob mob) {
        return mob instanceof EnderDragon || mob instanceof WitherBoss;
    }

    /** Biomass for a kill or a carcass. It also closes wounds. */
    public static void feed(Mob eater, int biomass) {
        if (eater instanceof HiveHeart heart) {
            heart.eat(biomass);
            return;
        }
        if (!eater.isAlive() || stage(eater) == 0 || isLarva(eater) || isBoss(eater)) {
            return;
        }
        if (eater instanceof Apex || eater instanceof Brood || eater instanceof HiveMind) { // it does not become anything else
            eater.heal(biomass);
            return;
        }
        int stage = stage(eater);
        int total = Math.max(eater.getAttachedOrElse(ModAttachments.BIOMASS, 0), needs(eater, stage - 1)) + biomass;
        eater.setAttached(ModAttachments.BIOMASS, total);
        eater.heal(biomass);
        grow(eater);
    }

    /** What it has to have eaten altogether to leave this stage. */
    private static int needs(Mob mob, int stage) {
        return (int) (BIOMASS[stage] * Pace.slower(mob.level()));
    }

    /** Goes into a cocoon if it has eaten enough and the world is ready for the next stage. */
    private static void grow(Mob mob) {
        int stage = stage(mob);
        if (stage < MAX_STAGE && stage < Outbreak.phase(mob.level()).maxStage() && mob.getAttachedOrElse(ModAttachments.BIOMASS, 0) >= needs(mob, stage) && !isCocoon(mob)) {
            spin(mob);
        }
    }

    /** Wraps a parasite in a cocoon. */
    public static void spin(Mob mob) {
        mob.setAttached(ModAttachments.HATCHES_AT, mob.level().getGameTime() + COCOON_TICKS);
        mob.ejectPassengers();
        mob.stopRiding();
        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.setAggressive(false);
        sound(mob, ModSounds.COCOON, 1);
    }

    // ------------------------------------------------------------ every tick

    /** Called for every mob on the server. */
    public static void tick(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level) || !mob.isAlive()) {
            return;
        }
        if (mob instanceof Villager villager) {
            Watch.tick(level, villager);
        }
        if (Descent.isOver(level)) {
            if (isTurning(mob)) {
                cure(mob); // whatever was in there is dead
            } else if (isParasite(mob)) {
                Descent.wither(level, mob);
            }
        }
        Long turnsAt = mob.getAttached(ModAttachments.TURNS_AT);
        if (turnsAt != null) {
            long left = turnsAt - level.getGameTime();
            int first = Outbreak.phase(level).firstStage();
            if (turnsAt == BORN) {
                take(mob, mob.getAttachedOrElse(ModAttachments.STAGE, first));
            } else if (left <= 0) {
                turn(mob, first);
                Outbreak.press(level, Outbreak.HOST_TAKEN);
            } else if (left <= TURNING_TICKS) {
                suffer(mob, TURNING_TICKS - (int) left);
            } else if (left % 200 == 0) {
                particles(mob, ModParticles.FLIES, 2); // the only thing that gives it away
            }
            return;
        }
        int stage = stage(mob);
        if (stage == 0) {
            return;
        }
        Long hatchesAt = mob.getAttached(ModAttachments.HATCHES_AT);
        if (hatchesAt != null) {
            cocoon(mob, hatchesAt - level.getGameTime(), stage);
            return;
        }
        if (mob.tickCount % 100 == 0 && !hasOwnBody(mob) && !mob.isBaby() && ParasiteKind.of(mob.getType()) != null) {
            turn(mob, stage); // a taken calf has grown up
            return;
        }
        if (mob.tickCount % 40 == 0 && !hasOwnBody(mob)) {
            TakenMind.replace(mob); // some mobs go back to their old goals, such as a sulfur cube that spits out its block
        }
        if (mob.tickCount % 200 == 1) { // also right at the beginning
            if (!isLarva(mob) && !isBoss(mob) && !(mob instanceof Brood) && !(mob instanceof HiveMind)) {
                grow(mob); // the world may have changed since its last meal
            }
            sharpen(mob);
            harden(mob);
        }
        if (looksAround(mob) && mob.getTarget() != null && !(mob instanceof EnderDragon)) { // the dragon chooses again after every dive
            mob.setTarget(closest(mob, mob.getTarget()));
        }
        March.tick(level, mob);
        if (stage >= MAX_STAGE && !(mob instanceof HiveMind)) {
            Ascent.tick(level, mob);
        }
        if (!(mob instanceof Apex) && !(mob instanceof HiveMind)) { // it does not follow paths, and nothing stands in its way for long
            StagePowers.tick(level, mob, stage, mob.getTarget());
        }
        if (isBoss(mob)) {
            Moves.perform(mob); // the others do it instead of thinking, see MobMixin
        }
        if (mob instanceof EnderDragon dragon) {
            TakenDragon.hunt(level, dragon);
        }
        if (mob.isVehicle() && !Moves.isBusy(mob) && mob.getFirstPassenger() instanceof LivingEntity rider && isPrey(mob, rider)) {
            mob.ejectPassengers(); // somebody left the game in its jaws and came back
        }
        Moves.consider(level, mob, stage, mob.getTarget());
    }

    /** What can be heard and what drips while a host turns. How it moves is in Turning, on the client. */
    private static void suffer(Mob mob, int t) {
        float deep = 1.1F - 0.4F * t / TURNING_TICKS;
        if (t % 24 == 0) {
            particles(mob, ModParticles.FLIES, 2);
        }
        if (t % (t < FALLS ? 50 : 38) == 0) {
            sound(mob, ModSounds.COCOON_BEAT, deep);
        }
        if (t == 30 || t == 86 || t == 136) {
            sound(mob, ModSounds.CRAWL, deep);
        }
        for (int at : HEAVES) {
            if (t == at + 4) {
                sound(mob, ModSounds.VOMIT, deep);
            } else if (t > at + 6 && t < at + 20 && t % 3 == 0 && mob.level() instanceof ServerLevel level) { // out of its mouth
                Vec3 mouth = mob.position().add(Vec3.directionFromRotation(0, mob.yBodyRot).scale(mob.getBbWidth() * 0.8)).add(0, mob.getEyeHeight() * 0.7, 0);
                level.sendParticles(ModParticles.BLOOD, mouth.x, mouth.y, mouth.z, 3, 0.06, 0.05, 0.06, 0.03);
            }
        }
        if (isBoss(mob)) {
            return;
        }
        if (t >= FALLS) {
            sink(mob);
        }
        if (t == FALLS) {
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.setAggressive(false);
            mob.ejectPassengers();
            mob.stopRiding();
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
            sound(mob, ModSounds.SNAP, deep);
        } else if (t == FALLS + 32) {
            sound(mob, ModSounds.STEP_HEAVY, deep);
            sound(mob, ModSounds.SPLAT, deep);
            particles(mob, ModParticles.BLOOD, 6);
        } else if (t == RISES) {
            sound(mob, ModSounds.PULLED_UP, 1);
        }
        for (int at : PUSHES) {
            if (t == at) {
                sound(mob, ModSounds.SPROUT, deep + 0.2F);
            } else if (t == at + 9) {
                burst(mob, 16);
            }
        }
    }

    /** Made by this mod, with a mind of its own. */
    private static boolean hasOwnBody(Mob mob) {
        return mob instanceof Parasite || mob instanceof Apex || mob instanceof Brood || mob instanceof HiveMind;
    }

    /** The later it is, the farther they see. */
    private static void sharpen(Mob mob) {
        AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
        double senses = Outbreak.phase(mob.level()).senses;
        if (range != null && range.getBaseValue() < senses) {
            range.setBaseValue(senses);
        }
        mob.getNavigation().setCanOpenDoors(StagePowers.breaksDoors(mob)); // its paths lead through doors now, but it does not know how to open one
    }

    /** What flies does not stay in the air when it is helpless. */
    private static void sink(Mob mob) {
        mob.setYya(0); // a bee still beats its wings
        if (!mob.onGround() && !mob.isInWater()) {
            double y = Math.min(mob.getDeltaMovement().y, -0.25);
            if (mob.noPhysics) { // a vex would sink into the ground as well, or it is in there already
                y = mob.level().noCollision(mob) ? Entity.collideBoundingBox(mob, new Vec3(0, -0.25, 0), mob.getBoundingBox(), mob.level(), List.of()).y : 0.25;
            }
            mob.setDeltaMovement(0, y, 0);
        }
    }

    private static void cocoon(Mob mob, long left, int stage) {
        sink(mob);
        if (left > 0) {
            if (mob.tickCount % (left < 60 ? 6 : 20) == 0) {
                particles(mob, crumbs(), left < 60 ? 8 : 3);
                sound(mob, ModSounds.STRUGGLE, 0.8F);
            }
            return;
        }
        mob.removeAttached(ModAttachments.HATCHES_AT);
        setStage(mob, stage + 1);
        burst(mob, 90);
        sound(mob, ModSounds.HATCH, 1);
        sound(mob, ModSounds.voice(mob.getType()).cry(), 1.05F - 0.07F * stage);
        if (!isBoss(mob)) {
            grow(mob); // it may have eaten enough for the next stage already
        }
    }

    // ------------------------------------------------------------ noise and dirt

    public static ParticleOptions crumbs() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHER_WART_BLOCK.defaultBlockState());
    }

    public static void burst(Entity entity, int amount) {
        particles(entity, crumbs(), amount);
        particles(entity, ModParticles.BLOOD, amount / 3);
    }

    public static void particles(Entity entity, ParticleOptions particle, int amount) {
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(particle, entity.getX(), entity.getY(0.5), entity.getZ(), amount,
                    entity.getBbWidth() * 0.35, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.35, 0.08);
        }
    }

    public static void sound(Entity entity, SoundEvent sound, float pitch) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), 1, pitch);
    }
}
