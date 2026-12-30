package net.anas.hollowstar.journal;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.moves.MoveBook;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Players learn by looking, by scanning, by taking samples and by killing. The journal only shows what they know. */
public final class Learning {
    /** So many have to be killed to understand one without a scanner or a syringe. */
    public static final int KILLS = 3;
    private static final int EVERY = 10;
    private static final double SIGHT = 32;
    private static final double AIM = Math.cos(Math.toRadians(9));

    private Learning() {
    }

    /** One of the large ones is enough. There are never many of them. */
    public static int kills(EntityType<?> parasite) {
        return parasite == ModEntities.CHRYSALIS || parasite == ModEntities.HIVE_MIND || ModEntities.APEXES.containsValue(parasite) || parasite == ModEntities.BROODS.get(BroodKind.QUEEN) ? 1 : KILLS;
    }

    public static Journal of(Entity player) {
        return player.getAttachedOrElse(ModAttachments.JOURNAL, Journal.EMPTY);
    }

    public static void tick(ServerPlayer player) {
        if ((player.tickCount + player.getId()) % EVERY != 0 || player.isSpectator()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (LivingEntity parasite : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SIGHT), Infection::isParasite)) {
            Entry entry = new Entry(player, parasite);
            if (entry.page.hasSeen(entry.stage)) {
                continue;
            }
            Vec3 way = parasite.getBoundingBox().getCenter().subtract(eye);
            // a large one is seen from the corner of an eye
            double wide = Math.max(parasite.getBbWidth(), parasite.getBbHeight()) * 0.5 / Math.max(1, way.length());
            if (way.normalize().dot(look) > AIM - wide * 0.6 && player.hasLineOfSight(parasite)) {
                see(player, parasite);
            }
        }
    }

    private record Entry(String name, int stage, Journal.Entry page) {
        Entry(ServerPlayer player, LivingEntity parasite) {
            this(Learning.name(parasite), parasite instanceof Apex || parasite instanceof Brood || parasite instanceof HiveMind ? 0 : Infection.stage(parasite), of(player).of(Learning.name(parasite)));
        }
    }

    /** Every one of the Hollow has a page of its own. The others share one page for all their stages. */
    private static String name(LivingEntity parasite) {
        return MoveBook.name(parasite.getType()) + (parasite instanceof Apex apex ? "." + apex.stage() : "");
    }

    /** In the journal a taken cow is a Hollow Cow. Those that were never anything else have names of their own. */
    public static Component title(EntityType<?> parasite) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(parasite);
        String body = id.getPath().replaceFirst("^(infected|risen)_", "");
        boolean own = id.getNamespace().equals(HollowStar.MOD_ID);
        if (own && body.equals(id.getPath())) {
            return parasite.getDescription();
        }
        return Component.translatable("journal.hollowstar.taken", own ? Component.translatable("entity.minecraft." + body) : parasite.getDescription());
    }

    public static void see(ServerPlayer player, LivingEntity parasite) {
        Entry entry = new Entry(player, parasite);
        if (!entry.page.hasSeen(entry.stage)) {
            write(player, entry.name, entry.page.with(entry.stage));
            note(player, parasite, entry.page.seen() == 0 ? "new" : "stage", entry.stage);
        }
    }

    /** Scanned, or a sample was taken. */
    public static void study(ServerPlayer player, LivingEntity parasite) {
        Entry entry = new Entry(player, parasite);
        if (!entry.page.known() || !entry.page.hasSeen(entry.stage)) {
            write(player, entry.name, new Journal.Entry(entry.page.with(entry.stage).seen(), true, entry.page.killed()));
            note(player, parasite, entry.page.known() ? "stage" : "known", entry.stage);
        }
    }

    public static void killed(ServerPlayer player, LivingEntity parasite) {
        Entry entry = new Entry(player, parasite);
        int killed = entry.page.killed() + 1;
        boolean known = entry.page.known() || killed >= kills(parasite.getType());
        write(player, entry.name, new Journal.Entry(entry.page.with(entry.stage).seen(), known, killed));
        if (known && !entry.page.known()) {
            note(player, parasite, "known", entry.stage);
        } else if (!entry.page.hasSeen(entry.stage)) {
            note(player, parasite, entry.page.seen() == 0 ? "new" : "stage", entry.stage);
        }
    }

    private static void write(ServerPlayer player, String name, Journal.Entry page) {
        player.setAttached(ModAttachments.JOURNAL, of(player).with(name, page));
    }

    /** Only those who carry the book hear about it. The others remember it until they have one. */
    private static void note(ServerPlayer player, LivingEntity parasite, String what, int stage) {
        if (!player.getInventory().contains(item -> item.is(ModItems.PARASITE_JOURNAL))) {
            return;
        }
        Component name = parasite instanceof Apex apex ? Component.translatable(parasite.getType().getDescriptionId() + "." + apex.stage()) : title(parasite.getType());
        player.sendOverlayMessage(Component.translatable("message.hollowstar.journal." + what, name, stage).withStyle(ChatFormatting.DARK_AQUA));
        player.level().playSound(null, player.blockPosition(), ModSounds.WRITE, SoundSource.PLAYERS, 0.6F, 0.94F + player.getRandom().nextFloat() * 0.12F);
    }
}
