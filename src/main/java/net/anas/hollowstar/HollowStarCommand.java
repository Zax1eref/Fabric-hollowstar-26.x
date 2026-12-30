package net.anas.hollowstar;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.outbreak.Shower;
import net.anas.hollowstar.outbreak.Siege;
import net.anas.hollowstar.taint.Creep;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** /hollowstar infect, turn, evolve, merge, strike, cure, meteor, phase, pack, siege, shower, hive, cataclysm and star, to try everything without waiting for it. */
final class HollowStarCommand {
    private HollowStarCommand() {
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("hollowstar")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("infect").then(Commands.argument("targets", EntityArgument.entities())
                        .executes(c -> infect(c.getSource(), EntityArgument.getEntities(c, "targets"), 30))
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(c -> infect(c.getSource(), EntityArgument.getEntities(c, "targets"), IntegerArgumentType.getInteger(c, "percent"))))))
                .then(Commands.literal("turn").then(Commands.argument("targets", EntityArgument.entities())
                        .then(Commands.argument("stage", IntegerArgumentType.integer(1, Infection.MAX_STAGE))
                                .executes(c -> {
                                    int stage = IntegerArgumentType.getInteger(c, "stage");
                                    return each(c.getSource(), EntityArgument.getEntities(c, "targets"), "turn", mob -> {
                                        if (mob instanceof Apex || mob instanceof Brood || Infection.isLarva(mob) || Infection.stage(mob) == 0 && Infection.isParasite(mob)) {
                                            return false;
                                        }
                                        if (Infection.isParasite(mob)) {
                                            Infection.setStage(mob, stage);
                                        } else {
                                            Infection.turn(mob, stage);
                                        }
                                        return true;
                                    });
                                }))))
                .then(Commands.literal("evolve").then(Commands.argument("targets", EntityArgument.entities())
                        .executes(c -> each(c.getSource(), EntityArgument.getEntities(c, "targets"), "evolve", mob -> {
                            int stage = Infection.stage(mob);
                            if (stage == 0 || stage >= Infection.MAX_STAGE || mob instanceof Brood || Infection.isLarva(mob) || Infection.isCocoon(mob)) {
                                return false;
                            }
                            Infection.spin(mob);
                            return true;
                        }))))
                .then(Commands.literal("strike").then(Commands.argument("targets", EntityArgument.entities())
                        .executes(c -> each(c.getSource(), EntityArgument.getEntities(c, "targets"), "strike", Moves::provoke))))
                .then(Commands.literal("cure").then(Commands.argument("targets", EntityArgument.entities())
                        .executes(c -> each(c.getSource(), EntityArgument.getEntities(c, "targets"), "cure", Infection::cure, PlayerInfection::cure))))
                .then(Commands.literal("phase")
                        .executes(c -> phase(c.getSource()))
                        .then(Commands.literal("set").then(Commands.argument("phase", IntegerArgumentType.integer(0, Phase.LAST))
                                .executes(c -> {
                                    Outbreak.enter(c.getSource().getServer(), Phase.of(IntegerArgumentType.getInteger(c, "phase")));
                                    return phase(c.getSource());
                                }))))
                .then(Commands.literal("pack").executes(c -> {
                    int size = Hunts.send(c.getSource().getLevel(), c.getSource().getPlayerOrException(), atLeast(c.getSource(), Phase.INCUBATION)).size();
                    return tell(c.getSource(), size > 0, "pack", size);
                }))
                .then(Commands.literal("siege").executes(c -> {
                    boolean begun = Siege.begin(c.getSource().getServer().overworld(), c.getSource().getPlayerOrException().blockPosition(), atLeast(c.getSource(), Phase.FALLEN_VILLAGES));
                    return tell(c.getSource(), begun, "siege", 1);
                }))
                .then(Commands.literal("shower").executes(c -> {
                    Shower.begin(c.getSource().getServer().overworld(), atLeast(c.getSource(), Phase.BLOOD_SKY));
                    return tell(c.getSource(), true, "shower", 1);
                }))
                .then(Commands.literal("hive")
                        .then(Commands.literal("create").executes(c -> hive(c.getSource(), 1))
                                .then(Commands.argument("age", IntegerArgumentType.integer(1, HiveHeart.OLDEST)).executes(c -> hive(c.getSource(), IntegerArgumentType.getInteger(c, "age")))))
                        .then(Commands.literal("nearest").executes(c -> {
                            Hives.Hive hive = Hives.nearest(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
                            if (hive == null) {
                                c.getSource().sendFailure(Component.translatable("commands.hollowstar.hive.none"));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.translatable("commands.hollowstar.hive.nearest", hive.pos().getX(), hive.pos().getY(), hive.pos().getZ(), hive.age(), Hives.all(c.getSource().getLevel()).size()), false);
                            return hive.age();
                        }))
                        .then(Commands.literal("kill").executes(c -> {
                            HiveHeart heart = Hives.heart(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
                            if (heart == null) {
                                c.getSource().sendFailure(Component.translatable("commands.hollowstar.hive.none"));
                                return 0;
                            }
                            heart.kill(c.getSource().getLevel());
                            c.getSource().sendSuccess(() -> Component.translatable("commands.hollowstar.hive.kill"), true);
                            return 1;
                        })))
                .then(Commands.literal("ground")
                        .executes(c -> {
                            ServerLevel level = c.getSource().getLevel();
                            int stage = Taint.stage(level, BlockPos.containing(c.getSource().getPosition()).below());
                            c.getSource().sendSuccess(() -> Component.translatable("commands.hollowstar.ground", stage, Creep.awake(level)), false);
                            return stage;
                        })
                        .then(Commands.literal("infect").then(Commands.argument("blocks", IntegerArgumentType.integer(1, 20000)).executes(c ->
                                tell(c.getSource(), true, "ground.infect", Creep.soak(c.getSource().getLevel(), List.of(BlockPos.containing(c.getSource().getPosition())), IntegerArgumentType.getInteger(c, "blocks"))))))
                        .then(Commands.literal("clean").then(Commands.argument("reach", IntegerArgumentType.integer(1, 64)).executes(c ->
                                tell(c.getSource(), true, "ground.clean", Creep.clean(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()), IntegerArgumentType.getInteger(c, "reach")))))))
                .then(Commands.literal("merge").then(Commands.argument("targets", EntityArgument.entities()).executes(c -> {
                    int merged = Ascent.merge(c.getSource().getLevel(), EntityArgument.getEntities(c, "targets"));
                    return tell(c.getSource(), merged > 0, "merge", merged);
                })))
                .then(Commands.literal("cataclysm").executes(c -> tell(c.getSource(), Ascent.comeFor(c.getSource().getLevel(), c.getSource().getPlayerOrException(), null) != null, "cataclysm", 1)))
                .then(Commands.literal("star")
                        .then(Commands.literal("fall").executes(c -> tell(c.getSource(), Descent.fall(c.getSource().getPlayerOrException()), "star.fall", 1)))
                        .then(Commands.literal("rise").executes(c -> tell(c.getSource(), Descent.rise(c.getSource().getLevel()), "star.rise", 1))))
                .then(Commands.literal("meteor")
                        .executes(c -> {
                            boolean found = Meteors.launchNear(c.getSource().getLevel(), c.getSource().getPlayerOrException(), Meteors.clock(c.getSource().getServer().overworld()).fallen());
                            if (found) {
                                c.getSource().sendSuccess(() -> Component.translatable("commands.hollowstar.meteor"), true);
                            } else {
                                c.getSource().sendFailure(Component.translatable("commands.hollowstar.meteor.no_place"));
                            }
                            return found ? 1 : 0;
                        })
                        .then(Commands.literal("next").executes(c -> {
                            Meteors.Clock clock = Meteors.clock(c.getSource().getServer().overworld());
                            String days = String.format(Locale.ROOT, "%.1f", clock.left() / 24000.0);
                            c.getSource().sendSuccess(() -> Component.translatable("commands.hollowstar.meteor.next", days, clock.fallen()), false);
                            return (int) clock.left();
                        }))
                        .then(Commands.argument("target", BlockPosArgument.blockPos())
                                .executes(c -> meteor(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "target"), 2))
                                .then(Commands.argument("size", IntegerArgumentType.integer(1, 3))
                                        .executes(c -> meteor(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "target"), IntegerArgumentType.getInteger(c, "size"))))))));
    }

    private static int phase(CommandSourceStack source) {
        Phase phase = Outbreak.phase(source.getLevel());
        String days = String.format(Locale.ROOT, "%.1f", Outbreak.daysLeft(source.getServer()));
        source.sendSuccess(() -> phase.number() == Phase.LAST || phase == Phase.QUIET ? Component.translatable("commands.hollowstar.phase.open", phase.number(), phase.title())
                : Component.translatable("commands.hollowstar.phase", phase.number(), phase.title(), days), false);
        return phase.number();
    }

    /** In front of whoever asks, or as near as there is room. */
    private static int hive(CommandSourceStack source, int age) {
        ServerLevel level = source.getLevel();
        BlockPos place = Hunts.place(level, BlockPos.containing(source.getPosition()), 8, 24, pos -> Hives.isRoom(level, pos));
        if (place == null || Hives.found(level, place, age) == null) {
            source.sendFailure(Component.translatable("commands.hollowstar.hive.no_place"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.hollowstar.hive.create", place.getX(), place.getY(), place.getZ()), true);
        return age;
    }

    /** What belongs to a later phase looks at least like that phase. */
    private static Phase atLeast(CommandSourceStack source, Phase phase) {
        Phase now = Outbreak.phase(source.getLevel());
        return now.reached(phase) ? now : phase;
    }

    private static int tell(CommandSourceStack source, boolean done, String what, int count) {
        if (done) {
            source.sendSuccess(() -> Component.translatable("commands.hollowstar." + what, count), true);
        } else {
            source.sendFailure(Component.translatable("commands.hollowstar." + what + ".no_place"));
        }
        return done ? count : 0;
    }

    private static int meteor(CommandSourceStack source, BlockPos target, int size) {
        Meteors.launch(source.getLevel(), target, size, 1 + size, size);
        source.sendSuccess(() -> Component.translatable("commands.hollowstar.meteor"), true);
        return size;
    }

    /** Mobs are infected or not. The percentage is for players. */
    private static int infect(CommandSourceStack source, Collection<? extends Entity> targets, int percent) {
        return each(source, targets, "infect", mob -> {
            boolean healthy = !Infection.isParasite(mob) && !Infection.isTurning(mob);
            Infection.infect(mob, 0); // nobody types a command to wait for days
            return healthy && Infection.isTurning(mob);
        }, player -> {
            PlayerInfection.set(player, percent);
            return true;
        });
    }

    private static int each(CommandSourceStack source, Collection<? extends Entity> targets, String what, Predicate<Mob> action) {
        return each(source, targets, what, action, player -> false);
    }

    private static int each(CommandSourceStack source, Collection<? extends Entity> targets, String what, Predicate<Mob> action, Predicate<ServerPlayer> forPlayers) {
        int done = 0;
        for (Entity target : targets) {
            if (target instanceof Mob mob && action.test(mob) || target instanceof ServerPlayer player && forPlayers.test(player)) {
                done++;
            }
        }
        int count = done;
        source.sendSuccess(() -> Component.translatable("commands.hollowstar." + what, count), true);
        return done;
    }
}
