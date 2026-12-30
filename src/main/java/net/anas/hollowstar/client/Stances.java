package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.moves.Performance;
import net.anas.hollowstar.moves.Stance;
import net.anas.hollowstar.moves.Tether;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * What can be seen of a special move besides the limbs: turns of the whole body and the line to its prey. How the trunk and
 * the limbs draw back and strike is in {@link Momentum}.
 *
 * @param wind   from 0 to 1 during the warning
 * @param acting ticks since it began in earnest, below 0 before that
 * @param tether where the line goes, as seen from the feet of the mob, or null
 */
public record Stances(Stance stance, float wind, float acting, int length, Tether line, Vec3 mouth, @Nullable Vec3 tether) {
    public static final RenderStateDataKey<Stances> KEY = RenderStateDataKey.create(() -> "hollowstar:stance");

    public static @Nullable Stances of(LivingEntity mob, float partialTick) {
        Performance performance = Moves.performance(mob);
        if (performance == null) {
            return null;
        }
        float now = mob.level().getGameTime() + partialTick;
        Vec3 feet = mob.getPosition(partialTick);
        Vec3 look = Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot));
        Vec3 mouth = new Vec3(0, mob.getBbHeight() * 0.68, 0).add(look.scale(mob.getBbWidth() * 0.45));
        Entity victim = performance.tether() == Tether.NONE ? null : mob.level().getEntity(performance.victim());
        return new Stances(performance.stance(), performance.windUp(now), performance.acting(now), Math.max(1, performance.act()), performance.tether(), mouth,
                victim == null ? null : victim.getPosition(partialTick).add(0, victim.getBbHeight() * 0.5, 0).subtract(feet));
    }

    public boolean isGone() {
        return this.stance.gone && this.acting >= 0 && this.acting <= this.length;
    }

    /** After the body has been turned. Up is y and the front is -z. `h` is the height of the body. */
    public void pose(PoseStack pose, float h) {
        float wind = Mth.sin(this.wind * Mth.HALF_PI);
        boolean acts = this.acting >= 0;
        float t = Math.max(0, this.acting);
        switch (this.stance) {
            // whole turns, from where it wound up to, so that it ends facing its prey again
            case SPIN -> pose.rotateDegrees(Axis.YP, acts ? -70 + round(20, 70) * Math.min(t, this.length) : -70 * wind);
            case ROLL -> {
                pose.translate(0, h * 0.5F, 0);
                pose.rotateDegrees(Axis.XP, acts ? 20 - round(18, 20) * Math.min(t, this.length) : 20 * wind);
                pose.translate(0, -h * 0.5F, 0);
            }
            case SINK -> pose.translate(0, acts ? 0 : -1.15F * h * wind * wind, 0);
            default -> {
            }
        }
    }

    /** About `speed` degrees per tick, but so that whole turns and `rest` degrees are done at the end. */
    private float round(float speed, float rest) {
        return (Math.max(1, Math.round((speed * this.length - rest) / 360)) * 360 + rest) / this.length;
    }

    // ------------------------------------------------------------ the line to its prey

    /** Before anything has been turned: the origin is at the feet of the mob. */
    public void submitTether(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (this.tether == null || this.line == Tether.NONE) {
            return;
        }
        float out = Math.clamp((this.acting + 0.5F) / 2.5F, 0.05F, 1);
        Vec3 from = this.mouth;
        Vec3 to = from.lerp(this.tether, out);
        double length = to.subtract(from).length();
        if (length < 0.05) {
            return;
        }
        Identifier texture = HollowStar.id("textures/entity/moves/tether_" + this.line.name().toLowerCase(Locale.ROOT) + ".png");
        RenderType type = RenderTypes.entityCutout(texture);
        float width = switch (this.line) {
            case TONGUE -> 0.13F;
            case TENTACLE -> 0.2F;
            case WORM -> 0.24F;
            case CHAIN -> 0.16F;
            case STING -> 0.14F;
            default -> 0.12F;
        };
        // wild at first, tight once it holds
        double wave = length * (this.line == Tether.CHAIN ? 0.02 : 0.05) * (1 + 3 * Math.exp(-Math.max(0, this.acting) * 0.3));
        double sag = this.line == Tether.CHAIN ? length * 0.05 : 0;
        int light = state.lightCoords;
        int n = Math.clamp((int) (length * 2.5), 4, 40);
        Vec3 along = to.subtract(from).normalize();
        Vec3 side = along.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(along).normalize();
        Vec3[] points = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double k = (double) i / n;
            double free = Math.sin(k * Math.PI);
            double phase = k * 9 - state.ageInTicks * 0.9;
            points[i] = from.lerp(to, k).add(side.scale(Math.sin(phase) * wave * free)).add(up.scale(Math.cos(phase * 0.8) * wave * 0.6 * free - sag * free));
        }
        Vec3 a = side.add(up).normalize().scale(width);
        Vec3 b = side.subtract(up).normalize().scale(width);
        collector.order(1).submitCustomGeometry(pose, type, (matrix, buffer) -> {
            ribbon(matrix, buffer, points, a, light, length);
            ribbon(matrix, buffer, points, b, light, length);
        });
    }

    private static void ribbon(PoseStack.Pose matrix, VertexConsumer buffer, Vec3[] points, Vec3 half, int light, double length) {
        int n = points.length - 1;
        for (int i = 0; i < n; i++) {
            float v0 = (float) (length * i / n);
            float v1 = (float) (length * (i + 1) / n);
            // slightly thinner towards the prey
            Vec3 h0 = half.scale(1.15 - 0.45 * i / n);
            Vec3 h1 = half.scale(1.15 - 0.45 * (i + 1) / n);
            vertex(matrix, buffer, points[i].subtract(h0), 0, v0, light, -1);
            vertex(matrix, buffer, points[i].add(h0), 1, v0, light, -1);
            vertex(matrix, buffer, points[i + 1].add(h1), 1, v1, light, -1);
            vertex(matrix, buffer, points[i + 1].subtract(h1), 0, v1, light, -1);
        }
    }

    static void vertex(PoseStack.Pose matrix, VertexConsumer buffer, Vec3 at, float u, float v, int light, int colour) {
        buffer.addVertex(matrix, (float) at.x, (float) at.y, (float) at.z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix, 0, 1, 0);
    }
}
