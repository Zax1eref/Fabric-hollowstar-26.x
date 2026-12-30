package net.anas.hollowstar.infection;

import com.mojang.serialization.Codec;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.journal.Journal;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.moves.Act;
import net.anas.hollowstar.moves.Performance;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.taint.TaintMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.List;

/** What the infection remembers about a body. Everything is saved with it. */
public final class ModAttachments {
    /** A larva got in: the game time at which this healthy mob turns. */
    public static final AttachmentType<Long> TURNS_AT = AttachmentRegistry.create(HollowStar.id("turns_at"), b -> b
            .persistent(Codec.LONG).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    /** The stage of a taken mob that keeps its own body. Mobs with a body of their own store it in {@link Parasite}. */
    public static final AttachmentType<Integer> STAGE = AttachmentRegistry.create(HollowStar.id("stage"), b -> b
            .persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

    /** The game time at which a cocoon opens. */
    public static final AttachmentType<Long> HATCHES_AT = AttachmentRegistry.create(HollowStar.id("hatches_at"), b -> b
            .persistent(Codec.LONG).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    /** Everything a parasite has eaten so far. */
    public static final AttachmentType<Integer> BIOMASS = AttachmentRegistry.create(HollowStar.id("biomass"), b -> b.persistent(Codec.INT));

    /** The game time at which this mob took the first bite of the meal it is bent over. */
    public static final AttachmentType<Long> EATING = AttachmentRegistry.create(HollowStar.id("eating"), b -> b
            .syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    /** How far the infection of a player is, from 0 to 100. Whoever dies starts again without it. */
    public static final AttachmentType<Float> PLAYER_INFECTION = AttachmentRegistry.create(HollowStar.id("player_infection"), b -> b
            .persistent(Codec.FLOAT).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.all()));

    /** What a cleric has left of the serum. See {@link net.anas.hollowstar.outbreak.Watch}. */
    public static final AttachmentType<Integer> SERUM = AttachmentRegistry.create(HollowStar.id("serum"), b -> b.persistent(Codec.INT));

    /** The body of this dead player got up. They are told about it when they come back. */
    public static final AttachmentType<Boolean> ROSE = AttachmentRegistry.create(HollowStar.id("rose"), b -> b.persistent(Codec.BOOL));

    /** What a player has found out so far. Nobody else gets to read it. */
    public static final AttachmentType<Journal> JOURNAL = AttachmentRegistry.create(HollowStar.id("journal"), b -> b
            .persistent(Journal.CODEC).copyOnDeath().syncWith(Journal.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

    /** When the next meteor comes. Belongs to the overworld. */
    public static final AttachmentType<Meteors.Clock> METEOR_CLOCK = AttachmentRegistry.create(HollowStar.id("meteor_clock"), b -> b.persistent(Meteors.Clock.CODEC));

    /** How far the world has fallen, from 0 to 10. Belongs to the whole server. */
    public static final AttachmentType<Integer> PHASE = AttachmentRegistry.create(HollowStar.id("phase"), b -> b
            .persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

    public static final AttachmentType<Outbreak.Clock> OUTBREAK_CLOCK = AttachmentRegistry.create(HollowStar.id("outbreak_clock"), b -> b.persistent(Outbreak.Clock.CODEC));

    /** Ticks until the next village is raided and until the next shower. Both belong to the whole server. */
    public static final AttachmentType<Long> NEXT_SIEGE = AttachmentRegistry.create(HollowStar.id("next_siege"), b -> b.persistent(Codec.LONG));
    public static final AttachmentType<Long> NEXT_SHOWER = AttachmentRegistry.create(HollowStar.id("next_shower"), b -> b.persistent(Codec.LONG));

    /** Every hive of a world, and ticks until the next one. Both belong to one dimension. */
    public static final AttachmentType<List<Hives.Hive>> HIVES = AttachmentRegistry.create(HollowStar.id("hives"), b -> b.persistent(Hives.Hive.CODEC.listOf()));
    public static final AttachmentType<Long> NEXT_HIVE = AttachmentRegistry.create(HollowStar.id("next_hive"), b -> b.persistent(Codec.LONG));

    /** How far every block of a chunk is taken. Players are told by {@link net.anas.hollowstar.taint.Taint}. */
    public static final AttachmentType<TaintMap> TAINT = AttachmentRegistry.create(HollowStar.id("taint"), b -> b.persistent(TaintMap.CODEC));

    /** The one giant that walks this world, and ticks until the next one. Both belong to the overworld. */
    public static final AttachmentType<Ascent.Last> LAST = AttachmentRegistry.create(HollowStar.id("last_form"), b -> b.persistent(Ascent.Last.CODEC));
    public static final AttachmentType<Long> NEXT_LAST = AttachmentRegistry.create(HollowStar.id("next_last_form"), b -> b.persistent(Codec.LONG));

    /** Where the star is: 0 in the sky, 1 down here, 2 dead. See {@link Descent}. Belongs to the whole server. */
    public static final AttachmentType<Integer> STAR = AttachmentRegistry.create(HollowStar.id("star"), b -> b
            .persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

    /** The Xenyx while it is down here, and ticks until it comes on its own. Both belong to the overworld. */
    public static final AttachmentType<Descent.Mind> MIND = AttachmentRegistry.create(HollowStar.id("mind"), b -> b.persistent(Descent.Mind.CODEC));
    public static final AttachmentType<Long> NEXT_MIND = AttachmentRegistry.create(HollowStar.id("next_mind"), b -> b.persistent(Codec.LONG));

    /** This parasite is on its way somewhere with others. */
    public static final AttachmentType<March> MARCH = AttachmentRegistry.create(HollowStar.id("march"), b -> b.persistent(March.CODEC));

    /** The special move that a mob is in the middle of. Gone when the mob is unloaded. */
    public static final AttachmentType<Act> ACT = AttachmentRegistry.create(HollowStar.id("act"));

    /** What players see of it. */
    public static final AttachmentType<Performance> PERFORMANCE = AttachmentRegistry.create(HollowStar.id("performance"), b -> b
            .syncWith(Performance.CODEC, AttachmentSyncPredicate.all()));

    /** The game time from which the next special move is allowed. */
    public static final AttachmentType<Long> NEXT_MOVE = AttachmentRegistry.create(HollowStar.id("next_move"));

    private ModAttachments() {
    }

    static void register() {
        // Loading the class registers everything above.
    }
}
