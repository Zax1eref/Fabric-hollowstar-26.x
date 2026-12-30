package net.anas.hollowstar.infection;

import net.anas.hollowstar.taint.Taint;
import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.item.MedicineItem;
import net.anas.hollowstar.item.ScannerItem;
import net.anas.hollowstar.journal.Learning;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Watch;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jspecify.annotations.Nullable;

/** Everything that happens to an infection from outside: fights, deaths, conversions and medicine. */
public final class InfectionEvents {
    private static final float SPREAD = 0.25F;
    private static final float SPREAD_FAST = 0.5F;
    private static final int KILL = 10;
    private static final int KILL_PERSON = 25;
    private static final int SAMPLE_COOLDOWN = 10;
    /** Blocks from which iron golems come to help. By themselves they only see 16. */
    private static final double CALLS = 32;

    private InfectionEvents() {
    }

    public static void register() {
        ModAttachments.register();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfectionEvents::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> spread(victim, source, base, taken));
        ServerLivingEntityEvents.AFTER_DEATH.register(InfectionEvents::death);
        ServerLivingEntityEvents.MOB_CONVERSION.register((before, after, how) -> converted(before, after));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.hasAttached(ModAttachments.STAGE)) {
                TakenMind.replace(mob); // minds are not saved
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(Infection::skip);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Infection.forget());
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
            PlayerInfection.tick(player);
            Dread.tick(player);
            Learning.tick(player);
        }));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> {
            if (!alive && before.hasAttached(ModAttachments.ROSE)) {
                after.removeAttached(ModAttachments.ROSE);
                BlockPos place = before.blockPosition();
                after.sendSystemMessage(Component.translatable("message.hollowstar.rose", place.getX(), place.getY(), place.getZ()).withStyle(ChatFormatting.DARK_PURPLE));
            }
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level instanceof ServerLevel server && Taint.stage(server, hit.getBlockPos()) == Taint.WHOLE) {
                BlockState state = server.getBlockState(hit.getBlockPos());
                Rot.digest(server, hit.getBlockPos(), player);
                if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    Rot.digest(server, ChestBlock.getConnectedBlockPos(hit.getBlockPos(), state), player);
                }
            }
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> use(player, hand, entity));
    }

    /** Parasites do not hurt each other, and one that outgrew its tunnel does not suffocate. */
    private static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (Moves.isGone(victim) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (!Infection.isParasite(victim)) {
            return true;
        }
        Entity attacker = source.getEntity();
        return (attacker == null || attacker == victim || !Infection.isParasite(attacker)) && !source.is(DamageTypes.IN_WALL);
    }

    private static void spread(LivingEntity victim, DamageSource source, float base, float taken) {
        if (source.getEntity() instanceof Brood face && face.wearer() == victim) {
            return; // what it does to its wearer it does itself
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof Player liar && taken > 0) {
            liar.removeEffect(ModEffects.KIN); // now they know
        }
        // special moves hit often, and each of these hits only counts for what it is worth
        boolean move = attacker instanceof Mob mob && (Moves.isBusy(mob) || source.getDirectEntity() instanceof Shot || source.getDirectEntity() instanceof Blight);
        float share = move ? (float) Math.min(1, base / Infection.strength((Mob) attacker)) : 1;
        if (taken > 0 && attacker != null && victim instanceof ServerPlayer player && Infection.isParasite(attacker)) {
            PlayerInfection.bitten(player, attacker, share);
            return;
        }
        if (taken > 0 && victim instanceof AbstractVillager && !Infection.isParasite(victim) && attacker instanceof Mob mob && Infection.isParasite(mob)) {
            victim.level().getEntitiesOfClass(IronGolem.class, victim.getBoundingBox().inflate(CALLS), golem -> golem.getTarget() == null && !Infection.isParasite(golem) && !Infection.isTurning(golem))
                    .forEach(golem -> golem.setTarget(mob));
        }
        if (taken > 0 && attacker != null && Infection.isParasite(attacker) && !Infection.isLarva(attacker) && Infection.canTake(victim)
                && victim.getRandom().nextFloat() < (attacker.is(ModTags.SPREADS_FAST) ? SPREAD_FAST : SPREAD) * share) {
            Infection.infect((Mob) victim);
        }
    }

    private static void death(LivingEntity dead, DamageSource source) {
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        weigh(level, dead, source.getEntity());
        if (source.getEntity() instanceof ServerPlayer player && Infection.isParasite(dead)) {
            Learning.killed(player, dead);
        }
        if (dead instanceof HiveHeart || dead instanceof Chrysalis) {
            return; // there is no body to leave behind
        }
        HiveHeart hive = Infection.isParasite(dead) ? null : Hives.under(level, dead.blockPosition());
        if (hive != null) {
            hive.eat(dead instanceof Player || dead instanceof AbstractVillager ? KILL_PERSON * 2 : KILL * 2); // the ground drinks
        }
        if (source.getEntity() instanceof Mob killer && killer != dead && Infection.isParasite(killer)) {
            Infection.feed(killer, dead instanceof Player || dead instanceof AbstractVillager ? KILL_PERSON : KILL);
        }
        if (dead instanceof Mob mob) {
            Moves.stop(mob);
        }
        if (dead instanceof Mob mob && !(dead instanceof Apex) && !(dead instanceof Brood brood && !brood.kind().leavesBody())) { // they fall apart instead
            Carcass.leave(level, mob, source, ParasiteLoot.remains(level, mob, source));
        }
    }

    /** Every death brings the end closer or pushes it back. */
    private static void weigh(ServerLevel level, LivingEntity dead, @Nullable Entity killer) {
        boolean parasite = Infection.isParasite(dead);
        if (parasite && killer instanceof Player) {
            Outbreak.press(level, Outbreak.PARASITE_KILLED * Math.max(1, Infection.stage(dead)));
        } else if (!parasite && killer != null && Infection.isParasite(killer)) {
            Outbreak.press(level, dead instanceof Player || dead instanceof AbstractVillager ? Outbreak.PERSON_KILLED : Outbreak.ANIMAL_KILLED);
        }
    }

    /** A taken zombie that drowns stays taken, and so do the pieces of a taken slime. */
    private static void converted(Mob before, Mob after) {
        if (after instanceof Parasite) {
            return;
        }
        Long turnsAt = before.getAttached(ModAttachments.TURNS_AT);
        if (turnsAt != null) {
            after.setAttached(ModAttachments.TURNS_AT, turnsAt);
        }
        if (Infection.isParasite(before)) {
            after.setAttached(ModAttachments.BIOMASS, before.getAttachedOrElse(ModAttachments.BIOMASS, 0));
            Infection.setStage(after, Infection.stage(before));
        }
    }

    private static InteractionResult use(Player player, InteractionHand hand, Entity entity) {
        ItemStack item = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(item)) {
            return InteractionResult.PASS;
        }
        if (item.getItem() instanceof ScannerItem scanner && entity instanceof LivingEntity living) {
            return scanner.scan(player, hand, living);
        }
        if (item.is(ModItems.EMPTY_SYRINGE) && carriesParasite(entity)) {
            return sample(player, hand, item, entity);
        }
        if (item.getItem() instanceof MedicineItem medicine && entity instanceof Player) {
            if (entity instanceof ServerPlayer patient) {
                medicine.treat(patient);
                Infection.particles(patient, ModParticles.SHADE, 12);
                useUp(player, item);
            }
            return InteractionResult.SUCCESS;
        }
        if (!(entity instanceof Mob mob)) {
            return InteractionResult.PASS;
        }
        if (Rot.feed(player, mob, item)) {
            return InteractionResult.SUCCESS;
        }
        boolean serum = item.is(ModItems.CURATIVE_SERUM);
        if (Infection.isParasite(mob)) {
            if (serum && hand == InteractionHand.MAIN_HAND && !player.level().isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.hollowstar.too_late", mob.getDisplayName()));
            }
            return mob instanceof Parasite && !serum ? InteractionResult.PASS : InteractionResult.FAIL; // nobody trades with or rides a taken body
        }
        if (!serum) {
            return InteractionResult.PASS;
        }
        if (!Infection.isSick(mob)) {
            if (!(mob instanceof Villager healer) || !Watch.isHealer(healer)) {
                return InteractionResult.PASS;
            }
            if (player.level() instanceof ServerLevel level) { // for the others in the village
                healer.setAttached(ModAttachments.SERUM, Watch.serum(healer) + 1);
                level.broadcastEntityEvent(healer, EntityEvent.VILLAGER_HAPPY);
                player.sendOverlayMessage(Component.translatable("message.hollowstar.stocked", healer.getDisplayName(), Watch.serum(healer)));
                useUp(player, item);
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.level().isClientSide()) {
            Infection.treat(mob);
            useUp(player, item);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean carriesParasite(Entity entity) {
        return Infection.isParasite(entity) || Infection.isTurning(entity) || entity instanceof Carcass carcass && carcass.isInfected();
    }

    /** Draws blood. Those that can still feel it do not like it. */
    private static InteractionResult sample(Player player, InteractionHand hand, ItemStack syringe, Entity from) {
        if (player.level() instanceof ServerLevel level) {
            player.getCooldowns().addCooldown(syringe, SAMPLE_COOLDOWN);
            player.setItemInHand(hand, ItemUtils.createFilledResult(syringe, player, new ItemStack(ModItems.SAMPLING_SYRINGE)));
            Infection.burst(from, 6);
            Infection.sound(from, ModSounds.SYRINGE, 1);
            if (Infection.isParasite(from)) {
                if (player instanceof ServerPlayer reader && from instanceof LivingEntity parasite) {
                    Learning.study(reader, parasite);
                }
                from.hurtServer(level, level.damageSources().playerAttack(player), 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void useUp(Player player, ItemStack medicine) {
        UseRemainder rest = medicine.get(DataComponents.USE_REMAINDER);
        medicine.consume(1, player);
        if (rest != null && !player.hasInfiniteMaterials()) {
            player.handleExtraItemsCreatedOnUse(rest.convertInto().create());
        }
    }
}
