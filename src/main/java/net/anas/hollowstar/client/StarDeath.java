package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The end of the star. It looks up to where it came from and tries to get there, and then nothing holds it any more. On the ground
 * those it is made of die one after the other, while its eye searches for whoever did this and does not let go of them.
 * The eye gives way, and what is left is drawn into its own pupil.
 */
final class StarDeath {
    /** The radius of the eye with its lids, and from its middle to the ground while it lives: in pixels of the model. */
    private static final float ROUND = 26;
    private static final float HEIGHT = 74;
    /** The same when it has fallen: it is heavy enough to dent the ground. */
    private static final float LIES = 21;
    /** How far it gets on its way home, in blocks of the model. */
    private static final float RISE = 2;
    /** Where it looks: the tick, down and to its left, in degrees. The last one is on whoever watches it. */
    private static final float[][] GLANCES = {{34, -62, 0}, {HiveMind.LANDS + 4, -58, 6}, {HiveMind.LANDS + 30, 8, 44}, {HiveMind.LANDS + 54, -8, -46}};
    private static final float FINDS = HiveMind.LANDS + 80;

    private enum Kind {
        EYE, LID, RIM, HEAD, LOBE, CROWN, ARM, SPEAKER
    }

    /** @param turn its place among those of its kind, and `late` when it is swallowed: 0 for the first, 1 for the last */
    private record Piece(ModelPart part, Kind kind, int turn, float late) {
    }

    private final List<Piece> pieces = new ArrayList<>();

    StarDeath(ModelPart body) {
        int[] turns = new int[Kind.values().length];
        this.collect(body, turns);
    }

    private void collect(ModelPart above, int[] turns) {
        ((ModelPartAccessor) (Object) above).hollowstar$children().forEach((name, part) -> {
            Kind kind = switch (Limb.base(name)) {
                case "gaze" -> Kind.EYE;
                case "lid" -> Kind.LID;
                case "head" -> Kind.HEAD;
                case "lobe" -> Kind.LOBE;
                case "crown" -> Kind.CROWN;
                case "tentacle" -> Kind.ARM;
                case "speaker" -> Kind.SPEAKER;
                case "socket", "spike", "stump", "vessel" -> Kind.RIM;
                default -> null;
            };
            if (kind != null) {
                float late = switch (kind) {
                    case CROWN, ARM, SPEAKER -> 0;
                    case HEAD, RIM -> 0.3F;
                    case LOBE -> 0.5F;
                    case LID -> 0.8F;
                    case EYE -> 1;
                };
                int turn = turns[kind.ordinal()]++;
                this.pieces.add(new Piece(part, kind, turn, Math.min(1, late + turn % 7 * 0.03F)));
            } else if (name.equals("lids") || name.equals("mind")) {
                this.collect(part, turns);
            }
        });
    }

    private static float smooth(float t, float from, float to) {
        return ParasiteRenderState.smooth((t - from) / (to - from));
    }

    /** From 0 to 1 faster and faster, with one heavy bounce. */
    private static float drop(float t, float from, float to) {
        float x = (t - from) / (to - from);
        return x <= 0 ? 0 : x < 1 ? x * x : 1 - 0.07F * (float) Math.exp(-2.4F * (x - 1)) * Mth.abs(Mth.sin((x - 1) * 4.2F));
    }

    // ------------------------------------------------------------ all of it

    /** Moves the whole body. The origin is on the ground, and down is y. */
    static void pose(PoseStack pose, float t) {
        float side = 1;
        float falls = drop(t, HiveMind.LETS_GO, HiveMind.LANDS);
        float flinch = smooth(t, 0, 9) * (1 - smooth(t, 9, 40));
        float up = smooth(t, 16, HiveMind.LETS_GO - 6) * (1 - falls);
        float sags = smooth(t, HiveMind.BURSTS, HiveMind.BURSTS + 46);
        float middle = HEIGHT / 16;
        float down = falls * (HEIGHT - LIES) / 16 + 0.42F * sags;
        pose.translate(0, down - RISE * up - middle, 0);
        pose.rotateDegrees(Axis.ZP, side * (5 * up * Mth.sin(t * 0.05F) + 17 * falls + 4 * sags));
        pose.rotateDegrees(Axis.XP, 13 * flinch - 30 * up - 13 * falls + 6 * sags);
        float squash = falls >= 1 || t < HiveMind.LANDS ? 0 : 1.6F * (1 - falls);
        pose.scale(1 + 0.6F * squash, 1 - squash, 1 + 0.6F * squash);
        pose.translate(0, middle, 0);
    }

    /** Where its eye looks. */
    static void look(HiveMind mind, ParasiteRenderState state) {
        float t = state.deathTime;
        float pitch = state.xRot;
        float yaw = state.yRot;
        float from = 6;
        for (float[] glance : GLANCES) {
            float way = smooth(t, from, glance[0]);
            pitch = Mth.lerp(way, pitch, glance[1]);
            yaw = Mth.lerp(way, yaw, glance[2]);
            from = glance[0] + 6;
        }
        Entity watcher = Minecraft.getInstance().getCameraEntity();
        if (watcher != null && t > from) {
            Vec3 to = watcher.getEyePosition().subtract(mind.getX(), mind.getY() + LIES / 16 * state.scale, mind.getZ());
            float way = smooth(t, from, FINDS);
            // its body lies on its back a little, and the eye follows only two thirds of what a head does
            float down = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())) + 13;
            pitch = Mth.lerp(way, pitch, Math.clamp(down / 0.7F, -60, 60));
            yaw = Mth.lerp(way, yaw, Math.clamp(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90 - state.bodyRot) / 0.7F, -75, 75));
        }
        float blind = smooth(t, HiveMind.BURSTS, HiveMind.BURSTS + 30);
        state.xRot = Mth.lerp(blind, pitch, 34);
        state.yRot = yaw;
    }

    // ------------------------------------------------------------ what it is made of

    /** After everything has moved the way it moves in life. */
    void apply(float t) {
        float lands = drop(t, HiveMind.LANDS - 2, HiveMind.LANDS + 12);
        float bursts = smooth(t, HiveMind.BURSTS, HiveMind.BURSTS + 7);
        float sags = smooth(t, HiveMind.BURSTS + 4, HiveMind.BURSTS + 50);
        for (Piece piece : this.pieces) {
            ModelPart part = piece.part;
            int turn = piece.turn;
            switch (piece.kind) {
                case EYE -> {
                    float wide = 1 + 0.1F * bursts * (1 - sags) + 0.16F * sags;
                    part.xScale *= wide;
                    part.yScale *= 1 + 0.06F * bursts * (1 - sags) - 0.4F * sags;
                    part.zScale *= 1 - 0.3F * sags;
                    part.y += 9 * sags;
                }
                case LID -> { // wide open when it finds you, and then they fall shut
                    float shut = 0.34F * smooth(t, HiveMind.LANDS, HiveMind.LANDS + 6) * (1 - smooth(t, HiveMind.LANDS + 10, HiveMind.LANDS + 32));
                    shut -= 0.3F * smooth(t, FINDS - 12, FINDS + 6);
                    shut += 0.62F * smooth(t, FINDS + 24, HiveMind.BURSTS - 4);
                    shut -= 0.5F * bursts;
                    shut += 0.15F * sags; // the dead do not close their eyes
                    part.xRot += (turn == 0 ? -1 : 1) * shut; // the lower one comes first
                    part.y += turn == 0 ? 7 * sags : 0;
                }
                case HEAD -> { // the last breath of each of them
                    float dies = smooth(t, HiveMind.LANDS + 8 + 15 * turn, HiveMind.LANDS + 30 + 15 * turn);
                    part.xRot += 0.85F * dies;
                    part.y += 2.5F * dies;
                    part.z -= 1.5F * dies;
                }
                case LOBE -> {
                    float dies = smooth(t, HiveMind.LANDS + 20 + 12 * turn, HiveMind.LANDS + 50 + 12 * turn);
                    float size = 1 - 0.34F * dies;
                    part.xScale *= 1 - 0.2F * dies;
                    part.yScale *= size;
                    part.zScale *= size;
                    part.y += 5 * dies;
                }
                case CROWN -> { // those below it break when it lands, the others follow
                    float side = part.x >= 0 ? 1 : -1;
                    float at = part.y > 0 ? HiveMind.LANDS - 4 : HiveMind.crownFalls(turn);
                    float falls = drop(t, at, at + 15);
                    float angle = (float) Math.atan2(Math.abs(part.x), -part.y); // from straight up
                    part.zRot += side * (Mth.HALF_PI - angle) * falls;
                    part.y = Mth.lerp(falls, part.y, ROUND - 3 - 4 * (turn % 2));
                    part.x += side * (part.y > 0 && at < HiveMind.LANDS ? 8 : 16) * falls;
                    part.z += (turn % 3 - 1) * 9 * falls;
                }
                case ARM -> { // spread over the ground like the arms of something from the sea
                    float way = part.x / 21 * 1.35F;
                    part.zRot -= 1.3F * Mth.sin(way) * lands;
                    part.xRot += (turn % 2 == 0 ? -1.3F : 1.3F) * Mth.cos(way) * lands;
                    part.y += 4 * lands;
                }
                case SPEAKER -> { // thrown down in front of the eye. It sits up once more, when the eye has found somebody
                    float sits = smooth(t, FINDS - 4, FINDS + 22) * (1 - smooth(t, HiveMind.BURSTS - 2, HiveMind.BURSTS + 8));
                    part.y = Mth.lerp(lands, part.y, ROUND - 5);
                    part.z -= 27 * lands;
                    part.xRot = Mth.lerp(lands, part.xRot, -1.5F + 0.85F * sits);
                }
                case RIM -> {
                }
            }
            float gone = smooth(t, HiveMind.SWALLOWS + 34 * piece.late, HiveMind.SWALLOWS + 26 + 34 * piece.late);
            if (gone > 0) { // into the pupil
                boolean eye = piece.kind == Kind.EYE;
                float left = Math.max(0.02F, 1 - gone * gone);
                part.xScale *= left;
                part.yScale *= left;
                part.zScale *= left;
                if (!eye) {
                    part.x = Mth.lerp(gone, part.x, 0);
                    part.y = Mth.lerp(gone, part.y, 6);
                    part.z = Mth.lerp(gone, part.z, -14);
                    part.zRot += 0.9F * gone * gone;
                }
            }
        }
    }
}
